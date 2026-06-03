package com.yusufpolat.target.gamification

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Procedural Gamification Engine'in çekirdek sıralı seviye yapısı.
 *
 * Her tier:
 *  - Skaler `weightMultiplier` ile XP ekonomisini etkiler (Diamond × 2.5).
 *  - `glowColor` Canvas glow ringi için, `palette` ise rozet gövdesi gradient'ı için.
 *  - `displayName` Türkçe gösterim; `wireName` Room kolon değeri (sürüm uyumu için sabit).
 *
 * Sıralama:
 *   NONE < BRONZE < SILVER < GOLD < PLATINUM < DIAMOND
 *
 * NONE özel bir durum: rozet henüz hiç bir eşiği aşmamış (kilitli). UI'da kilit ikonu gösterir.
 */
enum class BadgeTier(
    val displayName: String,
    val wireName: String,
    val rank: Int,
    val weightMultiplier: Float,
    val palette: TierPalette,
) {
    NONE(
        displayName = "Kilitli",
        wireName = "NONE",
        rank = 0,
        weightMultiplier = 1.0f,
        palette = TierPalette(
            primary = Color(0xFF94A3B8),
            secondary = Color(0xFFCBD5E1),
            glow = Color(0xFF94A3B8),
            ringHighlight = Color(0xFFE2E8F0),
        ),
    ),
    BRONZE(
        displayName = "Bronz",
        wireName = "BRONZE",
        rank = 1,
        weightMultiplier = 1.0f,
        palette = TierPalette(
            primary = Color(0xFF92400E),
            secondary = Color(0xFFCD7F32),
            glow = Color(0xFFD97706),
            ringHighlight = Color(0xFFFEF3C7),
        ),
    ),
    SILVER(
        displayName = "Gümüş",
        wireName = "SILVER",
        rank = 2,
        weightMultiplier = 1.2f,
        palette = TierPalette(
            primary = Color(0xFF475569),
            secondary = Color(0xFFB5BAC2),
            glow = Color(0xFFC7CDD4),
            ringHighlight = Color(0xFFF1F5F9),
        ),
    ),
    GOLD(
        displayName = "Altın",
        wireName = "GOLD",
        rank = 3,
        weightMultiplier = 1.5f,
        palette = TierPalette(
            primary = Color(0xFFB45309),
            secondary = Color(0xFFFBBF24),
            glow = Color(0xFFFCD34D),
            ringHighlight = Color(0xFFFEF9C3),
        ),
    ),
    PLATINUM(
        displayName = "Platin",
        wireName = "PLATINUM",
        rank = 4,
        weightMultiplier = 2.0f,
        palette = TierPalette(
            primary = Color(0xFF0F766E),
            secondary = Color(0xFF67E8F9),
            glow = Color(0xFF22D3EE),
            ringHighlight = Color(0xFFCFFAFE),
        ),
    ),
    DIAMOND(
        displayName = "Elmas",
        wireName = "DIAMOND",
        rank = 5,
        weightMultiplier = 2.5f,
        palette = TierPalette(
            primary = Color(0xFF6D28D9),
            secondary = Color(0xFFC4B5FD),
            glow = Color(0xFFA78BFA),
            ringHighlight = Color(0xFFEDE9FE),
        ),
    );

    /** Bir sonraki tier; DIAMOND için kendisini döner (cap). */
    fun next(): BadgeTier = when (this) {
        NONE -> BRONZE
        BRONZE -> SILVER
        SILVER -> GOLD
        GOLD -> PLATINUM
        PLATINUM -> DIAMOND
        DIAMOND -> DIAMOND
    }

    fun isMaxed(): Boolean = this == DIAMOND

    fun isUnlocked(): Boolean = this != NONE

    companion object {
        /** Room okuma için güvenli parser; bilinmeyen değer NONE'a düşer. */
        fun fromWire(value: String?): BadgeTier =
            entries.firstOrNull { it.wireName.equals(value, ignoreCase = true) } ?: NONE

        /** Bir sonraki tier'a geçmek için eşik aşıldıysa kullanılır. */
        fun rankUp(from: BadgeTier, progress: Long, thresholds: TierThresholds): BadgeTier {
            var current = from
            while (!current.isMaxed() && progress >= thresholds.requiredFor(current.next())) {
                current = current.next()
            }
            return current
        }
    }
}

/**
 * Tier başına uygulanan renk paleti. UI tarafında [Brush.linearGradient]
 * veya [Brush.radialGradient] içinde kullanılır.
 */
data class TierPalette(
    val primary: Color,
    val secondary: Color,
    val glow: Color,
    val ringHighlight: Color,
)

/**
 * Spec başına özelleştirilmiş eşikler. Tüm tier'lar tek bir nesnede toplanır;
 * görev başına farklı eşikler (örn. "5/15/40/100/300 streak günü") tanımlanabilir.
 *
 * `requiredFor(tier)` o tier'a yükselmek için gereken **mutlak toplam ilerleme**'dir.
 */
data class TierThresholds(
    val bronze: Long,
    val silver: Long,
    val gold: Long,
    val platinum: Long,
    val diamond: Long,
) {
    init {
        require(bronze in 1..silver && silver <= gold && gold <= platinum && platinum <= diamond) {
            "Tier eşikleri artan sırada olmalı: $this"
        }
    }

    fun requiredFor(tier: BadgeTier): Long = when (tier) {
        BadgeTier.NONE -> 0L
        BadgeTier.BRONZE -> bronze
        BadgeTier.SILVER -> silver
        BadgeTier.GOLD -> gold
        BadgeTier.PLATINUM -> platinum
        BadgeTier.DIAMOND -> diamond
    }

    /** UI ilerleme bar'ı için sonraki tier'a kalan ilerleme oranı (0..1). */
    fun ringProgress(currentTier: BadgeTier, progress: Long): Float {
        if (currentTier.isMaxed()) return 1f
        val nextTier = currentTier.next()
        val floor = requiredFor(currentTier)
        val ceil = requiredFor(nextTier).coerceAtLeast(floor + 1)
        val span = (ceil - floor).coerceAtLeast(1L)
        val into = (progress - floor).coerceIn(0L, span)
        return into.toFloat() / span.toFloat()
    }

    companion object {
        /** En yaygın varsayılan: Streak / sayım tipi rozetler için. */
        val Default: TierThresholds = TierThresholds(
            bronze = 3,
            silver = 7,
            gold = 21,
            platinum = 60,
            diamond = 180,
        )

        /** Tek seferlik / zirve görevler için (örn. odak saati). */
        val Volume: TierThresholds = TierThresholds(
            bronze = 10,
            silver = 50,
            gold = 200,
            platinum = 750,
            diamond = 2_500,
        )

        /** XP / puan biriktiren rozetler için. */
        val Xp: TierThresholds = TierThresholds(
            bronze = 500,
            silver = 2_500,
            gold = 10_000,
            platinum = 35_000,
            diamond = 100_000,
        )
    }
}
