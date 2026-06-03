package com.yusufpolat.target.gamification

import kotlin.math.roundToInt

/**
 * Procedural Gamification Engine'in XP ekonomisi.
 *
 * Felsefe (BJ Fogg + Self-Determination Theory):
 *  - Yüksek ağırlıklı görevler (`%22` derin odak) düşük ağırlıklılara (`%2` küçük rutin) göre
 *    orantısız ödüllendirilir → istenen davranışın "yoğunluğu" pekişir.
 *  - Streak çarpanı dopamine-fazını arttırır: 3 günde x1.2, 7 günde x1.5, 30+ günde x2.0.
 *  - Tier çarpanı (`BadgeTier.weightMultiplier`) sadık kullanıcının uzun dönemde de
 *    "yeni-kullanıcı" hissi yaşamasını engeller.
 *
 * Tüm hesaplama saf fonksiyonlar — test edilebilir, UI-agnostik.
 */
object XpEconomyEngine {

    /** Bir görev tamamlandığında verilen ham XP (çarpansız). */
    fun baseXpFor(weight: Float): Int {
        val safe = weight.coerceIn(MIN_WEIGHT, MAX_WEIGHT)
        return (safe * BASE_XP_PER_UNIT_WEIGHT).roundToInt().coerceIn(MIN_XP, MAX_XP)
    }

    /**
     * Streak gün sayısına göre çarpan. Eşikler ürün üzerinde mikro-iteresyon yapılabilir.
     *
     *  - 0..2 gün   → 1.0×
     *  - 3..6 gün   → 1.2×
     *  - 7..29 gün  → 1.5×
     *  - 30+ gün    → 2.0×
     */
    fun streakMultiplier(streakDays: Int): Float = when {
        streakDays >= STREAK_TIER_3_DAYS -> 2.0f
        streakDays >= STREAK_TIER_2_DAYS -> 1.5f
        streakDays >= STREAK_TIER_1_DAYS -> 1.2f
        else -> 1.0f
    }

    /**
     * Tek bir görev tamamlama için final XP. Tier çarpanı opsiyonel — kullanıcı
     * o görev için herhangi bir tier kazanmışsa, o görevin tier'ı bonus verir.
     */
    fun awardFor(
        weight: Float,
        streakDays: Int,
        tier: BadgeTier = BadgeTier.NONE,
    ): XpAward {
        val base = baseXpFor(weight)
        val streakMul = streakMultiplier(streakDays)
        val tierMul = if (tier == BadgeTier.NONE) 1.0f else tier.weightMultiplier
        val totalMul = streakMul * tierMul
        val total = (base * totalMul).roundToInt().coerceAtLeast(MIN_XP)
        return XpAward(
            baseXp = base,
            streakMultiplier = streakMul,
            tierMultiplier = tierMul,
            totalMultiplier = totalMul,
            totalXp = total,
        )
    }

    /**
     * Tier yükseltme bonusu: bir rozet BRONZE → DIAMOND'a doğru atladığında verilen
     * yağmur ödülü. Süreklilik için "her tier ayrı kutlama" prensibi (variable reward).
     */
    fun tierUpgradeBonus(newTier: BadgeTier): Int = when (newTier) {
        BadgeTier.NONE -> 0
        BadgeTier.BRONZE -> 100
        BadgeTier.SILVER -> 300
        BadgeTier.GOLD -> 800
        BadgeTier.PLATINUM -> 2_000
        BadgeTier.DIAMOND -> 5_000
    }

    private const val BASE_XP_PER_UNIT_WEIGHT = 120f
    private const val MIN_WEIGHT = 0.01f
    private const val MAX_WEIGHT = 1.0f
    private const val MIN_XP = 2
    private const val MAX_XP = 240

    private const val STREAK_TIER_1_DAYS = 3
    private const val STREAK_TIER_2_DAYS = 7
    private const val STREAK_TIER_3_DAYS = 30
}

/**
 * XP hesaplamasının şeffaf raporu — UI rolling-number bileşeni hem
 * `+12 XP × 1.5 streak × 1.2 tier = +22 XP` açıklamasını gösterebilir.
 */
data class XpAward(
    val baseXp: Int,
    val streakMultiplier: Float,
    val tierMultiplier: Float,
    val totalMultiplier: Float,
    val totalXp: Int,
) {
    /** Kullanıcıya gösterilecek "x1.5" gibi etiket; 1.0× ise boş döner. */
    fun multiplierLabelOrNull(): String? {
        if (totalMultiplier <= 1.0f + EPSILON) return null
        val rounded = (totalMultiplier * 10).roundToInt() / 10f
        return "x%.1f".format(rounded)
    }

    companion object {
        private const val EPSILON = 0.001f
        val Zero: XpAward = XpAward(
            baseXp = 0,
            streakMultiplier = 1f,
            tierMultiplier = 1f,
            totalMultiplier = 1f,
            totalXp = 0,
        )
    }
}
