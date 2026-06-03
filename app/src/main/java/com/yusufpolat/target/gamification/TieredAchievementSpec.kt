package com.yusufpolat.target.gamification

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Procedural Gamification Engine'in **veri merkezli** rozet kataloğu.
 *
 * Her spec; ne ölçüldüğünü ([metric]), nasıl ölçüldüğünü ([category]),
 * tier eşiklerini ([thresholds]) ve UI sunumunu tek noktada toplar.
 *
 * Yeni bir rozet eklemek: bu listeye satır eklemek + (varsa) metriğe karşılık gelen
 * [AchievementAnalystInteractor] yan-etkisini güncellemek. Veritabanı şeması veya
 * UI tarafı dokunulmuyor — bu sayede "endüstri standardı"nın üstü ölçeklenebilirlik.
 */
data class TieredAchievementSpec(
    val key: String,
    val title: String,
    val tagline: String,
    val icon: ImageVector,
    val metric: AchievementMetric,
    val category: AchievementCategory,
    val thresholds: TierThresholds,
    /** UI: "Diamond → Mutlak Ustalık" gibi tier başına özelleştirilmiş alt başlık. */
    val tierNarratives: Map<BadgeTier, String> = emptyMap(),
) {
    fun narrativeFor(tier: BadgeTier): String =
        tierNarratives[tier] ?: tagline
}

/**
 * Engine'in ölçtüğü ham metrikler. Yeni metrik eklemek için:
 * 1) buraya enum girişi ekleyin
 * 2) [AchievementAnalystInteractor] içinde nasıl hesaplanacağını ekleyin
 *
 * Custom milestones için ayrıca [AchievementMetric.CUSTOM_HABIT_STREAK] kullanılır;
 * bunlar veritabanına dinamik olarak yazılır.
 */
enum class AchievementMetric {
    TOTAL_TASKS_COMPLETED,
    TOTAL_XP,
    LONGEST_STREAK_DAYS,
    CURRENT_STREAK_DAYS,
    FOCUS_SESSIONS_COMPLETED,
    EARLY_WAKE_CONSECUTIVE_DAYS,
    SUGAR_FREE_DISTINCT_DAYS,
    WATER_GOAL_DISTINCT_DAYS,
    SLEEP_CUTOFF_CONSECUTIVE_DAYS,
    WALK_TASK_COMPLETIONS,
    JOURNAL_ENTRY_COUNT,
    PERFECT_DAYS_COUNT,
    DISTINCT_CATEGORIES_COMPLETED,
    /** Custom (kullanıcı tanımlı, dinamik) görev için tespit edilen ardışık gün serisi. */
    CUSTOM_HABIT_STREAK,
}

enum class AchievementCategory {
    ROUTINE,
    FOCUS,
    HEALTH,
    MIND,
    MILESTONE,
    CUSTOM,
}

/**
 * Engine'in standart kataloğu — ürünün varsayılan rozet seti.
 *
 * Önemli: bu liste **kararlı key**'lerle çalışır (`uniform_dawn`, `focus_marathon` gibi).
 * Room'daki `UserAchievementEntity.achievementKey` bu değerlere referans verir,
 * bu sayede ID kaymaları olmadan rozet ekleyip çıkartılabilir.
 */
fun defaultTieredAchievementCatalog(): List<TieredAchievementSpec> = listOf(
    TieredAchievementSpec(
        key = "uniform_dawn",
        title = "Şafak Sözleşmesi",
        tagline = "Erken kalkış ritüelini sürdür.",
        icon = Icons.Outlined.WbSunny,
        metric = AchievementMetric.EARLY_WAKE_CONSECUTIVE_DAYS,
        category = AchievementCategory.ROUTINE,
        thresholds = TierThresholds(bronze = 3, silver = 7, gold = 21, platinum = 60, diamond = 150),
        tierNarratives = mapOf(
            BadgeTier.BRONZE to "3 sabah üst üste 05:30 kalkışı tamamladın.",
            BadgeTier.SILVER to "Bir hafta kesintisiz erken kalkış. Ritim oturuyor.",
            BadgeTier.GOLD to "21 günlük zincir — sirkadiyen ritmin demir gibi.",
            BadgeTier.PLATINUM to "60 gün! Vücut saatin artık alarmsız çalışıyor.",
            BadgeTier.DIAMOND to "150 sabah. Sen artık şafağın kendisisin.",
        ),
    ),
    TieredAchievementSpec(
        key = "iron_will",
        title = "Demir İrade",
        tagline = "Şekersiz beslenme günlerini biriktir.",
        icon = Icons.Outlined.LocalFireDepartment,
        metric = AchievementMetric.SUGAR_FREE_DISTINCT_DAYS,
        category = AchievementCategory.HEALTH,
        thresholds = TierThresholds(bronze = 5, silver = 15, gold = 45, platinum = 120, diamond = 365),
    ),
    TieredAchievementSpec(
        key = "focus_marathon",
        title = "Odak Maratoncusu",
        tagline = "Derin odak oturumlarını tamamla.",
        icon = Icons.Outlined.Psychology,
        metric = AchievementMetric.FOCUS_SESSIONS_COMPLETED,
        category = AchievementCategory.FOCUS,
        thresholds = TierThresholds(bronze = 10, silver = 50, gold = 200, platinum = 750, diamond = 2_000),
        tierNarratives = mapOf(
            BadgeTier.DIAMOND to "2000 oturum × 25dk ≈ 833 saat derin iş. Yarı-tanrı seviyesi.",
        ),
    ),
    TieredAchievementSpec(
        key = "pomodoro_pulse",
        title = "Pomodoro Nabzı",
        tagline = "25dk'lık derin iş bloklarını kovala.",
        icon = Icons.Outlined.Timer,
        metric = AchievementMetric.FOCUS_SESSIONS_COMPLETED,
        category = AchievementCategory.FOCUS,
        thresholds = TierThresholds(bronze = 25, silver = 100, gold = 300, platinum = 1_000, diamond = 3_000),
    ),
    TieredAchievementSpec(
        key = "zen_chain",
        title = "Zen Zinciri",
        tagline = "Günlük seriyi kırma.",
        icon = Icons.Outlined.AutoAwesome,
        metric = AchievementMetric.CURRENT_STREAK_DAYS,
        category = AchievementCategory.MILESTONE,
        thresholds = TierThresholds(bronze = 3, silver = 7, gold = 30, platinum = 100, diamond = 365),
        tierNarratives = mapOf(
            BadgeTier.GOLD to "30 gün kesintisiz. James Clear seni okuyor.",
            BadgeTier.DIAMOND to "365 gün. Sen bir alışkanlık değil, bir karaktersin.",
        ),
    ),
    TieredAchievementSpec(
        key = "experience_titan",
        title = "Deneyim Titanı",
        tagline = "Toplam XP'ni katla.",
        icon = Icons.Outlined.Bolt,
        metric = AchievementMetric.TOTAL_XP,
        category = AchievementCategory.MILESTONE,
        thresholds = TierThresholds.Xp,
    ),
    TieredAchievementSpec(
        key = "hydration_master",
        title = "Hidrasyon Ustası",
        tagline = "Su hedefi tutulan farklı günler.",
        icon = Icons.Outlined.WaterDrop,
        metric = AchievementMetric.WATER_GOAL_DISTINCT_DAYS,
        category = AchievementCategory.HEALTH,
        thresholds = TierThresholds(bronze = 5, silver = 20, gold = 60, platinum = 180, diamond = 365),
    ),
    TieredAchievementSpec(
        key = "lunar_routine",
        title = "Ay Rutini",
        tagline = "23:00 uyku ritüelinde ardışık günler.",
        icon = Icons.Outlined.Bedtime,
        metric = AchievementMetric.SLEEP_CUTOFF_CONSECUTIVE_DAYS,
        category = AchievementCategory.ROUTINE,
        thresholds = TierThresholds(bronze = 3, silver = 7, gold = 21, platinum = 60, diamond = 150),
    ),
    TieredAchievementSpec(
        key = "trail_walker",
        title = "Yol Yürüyen",
        tagline = "10 dk yürüyüş tamamlamaları.",
        icon = Icons.Outlined.Park,
        metric = AchievementMetric.WALK_TASK_COMPLETIONS,
        category = AchievementCategory.HEALTH,
        thresholds = TierThresholds(bronze = 10, silver = 30, gold = 100, platinum = 365, diamond = 1_000),
    ),
    TieredAchievementSpec(
        key = "mind_cartographer",
        title = "Zihin Kartografı",
        tagline = "Günlük yansıma kayıtları biriktir.",
        icon = Icons.Outlined.Spa,
        metric = AchievementMetric.JOURNAL_ENTRY_COUNT,
        category = AchievementCategory.MIND,
        thresholds = TierThresholds(bronze = 7, silver = 30, gold = 90, platinum = 240, diamond = 730),
    ),
    TieredAchievementSpec(
        key = "perfect_orbit",
        title = "Kusursuz Yörünge",
        tagline = "Bir günün tüm görevlerini bitirme sayısı.",
        icon = Icons.Outlined.RocketLaunch,
        metric = AchievementMetric.PERFECT_DAYS_COUNT,
        category = AchievementCategory.MILESTONE,
        thresholds = TierThresholds(bronze = 1, silver = 5, gold = 20, platinum = 75, diamond = 200),
    ),
    TieredAchievementSpec(
        key = "renaissance",
        title = "Rönesans Aklı",
        tagline = "Farklı kategorilerde aktif kal.",
        icon = Icons.Outlined.AutoAwesome,
        metric = AchievementMetric.DISTINCT_CATEGORIES_COMPLETED,
        category = AchievementCategory.MIND,
        thresholds = TierThresholds(bronze = 2, silver = 4, gold = 5, platinum = 6, diamond = 8),
    ),
)
