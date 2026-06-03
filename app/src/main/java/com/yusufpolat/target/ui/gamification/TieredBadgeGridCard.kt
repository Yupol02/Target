package com.yusufpolat.target.ui.gamification

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yusufpolat.target.gamification.AchievementCategory
import com.yusufpolat.target.gamification.BadgeTier
import com.yusufpolat.target.gamification.TieredAchievement

/**
 * Koleksiyon ızgarasında her bir rozeti gösteren grid kart.
 *
 *  - Madalyon (TieredBadgeMedallion) tier'a göre renk değiştirir.
 *  - Yeni unlock sinyali geldiğinde particle burst tetiklenir + haptic patlar.
 *  - Custom milestone'lar farklı bir "CUSTOM" rozetiyle ayırt edilir.
 */
@Composable
fun TieredBadgeGridCard(
    achievement: TieredAchievement,
    modifier: Modifier = Modifier,
    playBurst: Boolean = false,
    onBurstConsumed: () -> Unit = {},
    onClick: (TieredAchievement) -> Unit,
) {
    val view = LocalView.current
    val locked = !achievement.isUnlocked
    val palette = achievement.currentTier.palette
    val animatedProgress by animateFloatAsState(
        targetValue = achievement.ringProgress.coerceIn(0f, 1f),
        animationSpec = tween(700),
        label = "grid-progress",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (locked) 0.dp else 10.dp,
                shape = RoundedCornerShape(22.dp),
                spotColor = palette.glow.copy(alpha = 0.45f),
            )
            .clip(RoundedCornerShape(22.dp))
            .background(
                if (locked) Color(0xFFF3F4F6) else Color.White,
            )
            .border(
                1.dp,
                if (locked) Color(0xFFE5E7EB) else palette.glow.copy(alpha = 0.35f),
                RoundedCornerShape(22.dp),
            )
            .clickable {
                GamificationHaptics.cardOpen(view)
                onClick(achievement)
            }
            .padding(14.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            TieredBadgeMedallion(
                achievement = achievement,
                size = 92.dp,
                glowEnabled = !locked,
                triggerBurst = playBurst,
                onBurstConsumed = {
                    if (playBurst) {
                        GamificationHaptics.tierUpgrade(view, achievement.currentTier)
                        onBurstConsumed()
                    }
                },
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = achievement.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                color = if (locked) Color(0xFF64748B) else Color(0xFF1D3557),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MiniTierPill(achievement.currentTier)
                if (achievement.isCustom) {
                    CustomTag()
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (achievement.isMaxed) "MAX · ${achievement.progressCount}" else achievement.progressDisplay(),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (locked) Color(0xFF94A3B8) else palette.primary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (locked) Color(0xFFCBD5E1) else palette.glow,
                trackColor = if (locked) Color(0xFFE2E8F0) else palette.ringHighlight.copy(alpha = 0.45f),
            )
        }
    }
}

@Composable
private fun MiniTierPill(tier: BadgeTier) {
    if (tier == BadgeTier.NONE) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFFE5E7EB))
                .padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Text(
                "KİLİTLİ",
                fontSize = 8.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF64748B),
                letterSpacing = 0.8.sp,
            )
        }
        return
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(tier.palette.primary, tier.palette.secondary),
                ),
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            tier.displayName.uppercase(),
            fontSize = 8.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
            letterSpacing = 0.8.sp,
        )
    }
}

@Composable
private fun CustomTag() {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xFFFCE7F3))
            .border(1.dp, Color(0xFFEC4899).copy(alpha = 0.35f), RoundedCornerShape(999.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Text(
            "SANA ÖZEL",
            fontSize = 8.sp,
            fontWeight = FontWeight.Black,
            color = Color(0xFFBE185D),
            letterSpacing = 0.6.sp,
        )
    }
}

/** Filtreleme için kategori adı çevrimi. */
fun categoryDisplayLabel(category: AchievementCategory): String = when (category) {
    AchievementCategory.ROUTINE -> "Rutin"
    AchievementCategory.FOCUS -> "Odak"
    AchievementCategory.HEALTH -> "Sağlık"
    AchievementCategory.MIND -> "Zihin"
    AchievementCategory.MILESTONE -> "Kilometre"
    AchievementCategory.CUSTOM -> "Sana Özel"
}
