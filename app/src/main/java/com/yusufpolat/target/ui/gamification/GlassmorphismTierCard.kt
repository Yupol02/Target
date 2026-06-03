package com.yusufpolat.target.ui.gamification

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yusufpolat.target.gamification.BadgeTier
import com.yusufpolat.target.gamification.TieredAchievement

/**
 * Procedural Gamification Engine'in detay görünümü — bir rozete tıklandığında
 * açılan **glassmorphism** kart:
 *
 *  - Arka plan tier-paletinden türetilmiş gradient + blur layer ("buzlu cam").
 *  - Tier zinciri (BRONZE → DIAMOND) yatay göstergede: hangi tier'a ulaşıldı, sıradaki ne?
 *  - Linear progress bar bir sonraki tier'a ne kadar kaldığını gösterir.
 *  - Diamond'da progress full + "MAX" rozeti yanar.
 *
 *  Tasarım not: API 26+ `Modifier.blur` mevcut — sürüm uyumu sağlandı.
 */
@Composable
fun GlassmorphismTierCard(
    achievement: TieredAchievement,
    modifier: Modifier = Modifier,
) {
    val palette = achievement.currentTier.palette
    val progress = achievement.ringProgress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(900),
        label = "tier-card-progress",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(28.dp, RoundedCornerShape(28.dp), spotColor = palette.glow.copy(alpha = 0.55f))
            .clip(RoundedCornerShape(28.dp)),
    ) {
        // Buzlu cam katmanı: içerik yüksekliğine göre uzar (sabit minHeight yok).
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            palette.primary,
                            palette.secondary.copy(alpha = 0.85f),
                            palette.primary.copy(alpha = 0.95f),
                        ),
                    ),
                ),
        ) {
            // Glassmorphism "frost" overlay — minik beyaz spots + blur
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .blur(34.dp)
                    .background(Color.White.copy(alpha = 0.18f))
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.35f),
                                Color.White.copy(alpha = 0.05f),
                            ),
                        ),
                        shape = RoundedCornerShape(28.dp),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp)
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TieredBadgeMedallion(
                    achievement = achievement,
                    size = 96.dp,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = achievement.title,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = achievement.tagline,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    TierBadgeChip(achievement.currentTier)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            TierLadder(currentTier = achievement.currentTier)

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (achievement.isMaxed) "Mutlak ustalık" else "Sonraki tier'a ilerleme",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                )
                Text(
                    achievement.progressDisplay(),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50)),
                color = palette.ringHighlight,
                trackColor = Color.Black.copy(alpha = 0.25f),
            )
        }
    }
}

@Composable
fun TierBadgeChip(tier: BadgeTier) {
    val palette = tier.palette
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.Black.copy(alpha = 0.32f))
            .border(1.dp, palette.ringHighlight.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(palette.glow),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = tier.displayName.uppercase(),
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
            letterSpacing = 1.2.sp,
        )
    }
}

/**
 * BRONZE → DIAMOND zinciri. Geçilmiş tier'lar dolu renkte, gelecek tier'lar şeffaf.
 * Her tier küçük bir noktayla temsil edilir; ortadaki line ilerleme hissini güçlendirir.
 */
@Composable
fun TierLadder(currentTier: BadgeTier) {
    val tiers = listOf(
        BadgeTier.BRONZE,
        BadgeTier.SILVER,
        BadgeTier.GOLD,
        BadgeTier.PLATINUM,
        BadgeTier.DIAMOND,
    )
    Column {
        Text(
            text = "TIER YOLU",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp,
            color = Color.White.copy(alpha = 0.7f),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tiers.forEachIndexed { index, tier ->
                val reached = currentTier.rank >= tier.rank
                val palette = tier.palette
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (reached) 22.dp else 16.dp)
                            .shadow(
                                if (reached) 8.dp else 0.dp,
                                CircleShape,
                                spotColor = palette.glow,
                            )
                            .clip(CircleShape)
                            .background(
                                if (reached) {
                                    Brush.radialGradient(
                                        listOf(palette.ringHighlight, palette.primary),
                                    )
                                } else {
                                    Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.18f),
                                            Color.White.copy(alpha = 0.10f),
                                        ),
                                    )
                                },
                            )
                            .border(
                                1.dp,
                                if (reached) palette.ringHighlight else Color.White.copy(alpha = 0.25f),
                                CircleShape,
                            ),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = tier.displayName,
                        fontSize = 9.sp,
                        fontWeight = if (reached) FontWeight.Black else FontWeight.SemiBold,
                        color = if (reached) Color.White else Color.White.copy(alpha = 0.55f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
                if (index < tiers.lastIndex) {
                    Box(
                        modifier = Modifier
                            .height(2.dp)
                            .width(14.dp)
                            .background(
                                if (currentTier.rank > tier.rank) {
                                    tier.palette.ringHighlight.copy(alpha = 0.9f)
                                } else {
                                    Color.White.copy(alpha = 0.16f)
                                },
                            ),
                    )
                }
            }
        }
    }
}
