package com.yusufpolat.target.gamification

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * UI'ın bir solunumda tükettiği rozet snapshot'ı.
 *
 * - Saf (POKO), Compose'a bağımsız.
 * - Hem standart (`isCustom = false`) hem custom milestone (`isCustom = true`) bu modelle
 *   gösterilir → BadgesScreen tek liste, tek render yolu.
 * - [tierAwarded] o **bu analiz turunda** yeni atlanan tier (null = atlama yok).
 *   ViewModel bu sinyali yakalayıp Epic Celebration tetikler.
 */
data class TieredAchievement(
    val key: String,
    val title: String,
    val tagline: String,
    val icon: ImageVector,
    val category: AchievementCategory,
    val metric: AchievementMetric,
    val currentTier: BadgeTier,
    val progressCount: Long,
    val nextTierThreshold: Long,
    /** 0..1 — bir sonraki tier'a kadar ilerleme bandı. DIAMOND'da 1f. */
    val ringProgress: Float,
    val tierAwarded: BadgeTier? = null,
    val isCustom: Boolean = false,
    val thresholds: TierThresholds,
    val customSignature: String? = null,
) {
    val isUnlocked: Boolean get() = currentTier.isUnlocked()
    val isMaxed: Boolean get() = currentTier.isMaxed()

    /** UI rozet kartında gösterilecek alt-metrik etiketi (örn. "21 / 60"). */
    fun progressDisplay(): String {
        if (isMaxed) return "$progressCount · MAX"
        return "$progressCount / $nextTierThreshold"
    }
}
