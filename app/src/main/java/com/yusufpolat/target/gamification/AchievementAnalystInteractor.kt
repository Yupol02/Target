package com.yusufpolat.target.gamification

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import com.yusufpolat.target.data.Task
import java.time.LocalDate
import javax.inject.Inject

/**
 * Procedural Gamification Engine'in beyni.
 *
 * Sorumlulukları:
 *  1) Standart spec'leri (TieredAchievementSpec) ham veriden hesaplanan
 *     [AchievementMetric] değerleriyle [TieredAchievement] snapshot'larına dönüştürür.
 *  2) **Custom Milestone Engine**: Önceden tanımlanmamış bir görev (örn. "Gitar Çal")
 *     üst üste belli bir eşiği aşarsa, otomatik olarak CUSTOM_MILESTONE tipi rozet
 *     oluşturur — kullanıcının kendi alışkanlığını rozete dönüştürür.
 *
 * Tasarım: Saf — tüm I/O dışarıda; bu interactor sadece map ⇒ map dönüşümü yapar.
 * Test edilmesi kolay, ViewModel'siz çalışır.
 */
class AchievementAnalystInteractor @Inject constructor(
    private val catalog: List<TieredAchievementSpec>,
) {

    /** UseCase'in DB ön-yüklemesi için kullanması: katalog key'leri salt-okunur snapshot. */
    fun knownCatalogKeys(): List<String> = catalog.map { it.key }

    /**
     * Tek geçişte hem standart spec'leri hem dinamik (custom) milestone'ları analiz eder.
     *
     * Önceki durum [previousAchievements] (Room'dan okunan) tier yükseltmelerini tespit
     * etmek için karşılaştırılır; gerçekten yeni tier varsa `tierAwarded` doldurulur.
     */
    fun analyze(
        snapshot: AchievementSnapshotInput,
        previousAchievements: Map<String, BadgeTier>,
    ): AchievementAnalysisOutput {
        val metrics = computeMetrics(snapshot)
        val customMilestones = detectCustomMilestones(snapshot)

        val tiered = catalog.map { spec ->
            val current = metrics[spec.metric] ?: 0L
            buildTieredAchievement(
                spec = spec,
                rawProgress = current,
                previousTier = previousAchievements[spec.key] ?: BadgeTier.NONE,
            )
        }

        val customTiered = customMilestones.map { milestone ->
            val key = customMilestoneKey(milestone.taskSignature)
            buildCustomTieredAchievement(
                milestone = milestone,
                previousTier = previousAchievements[key] ?: BadgeTier.NONE,
            )
        }

        return AchievementAnalysisOutput(
            tieredAchievements = tiered + customTiered,
            detectedCustomMilestones = customMilestones,
        )
    }

    /**
     * Mevcut snapshot'tan tüm metrikleri tek seferde çıkar. Bu fonksiyon
     * mevcut [com.yusufpolat.target.data.BadgeLiveProgress] altyapısının
     * tier-aware muadili — tek kaynaktan gerçeği üretir.
     */
    private fun computeMetrics(snapshot: AchievementSnapshotInput): Map<AchievementMetric, Long> {
        val tasks = snapshot.tasks
        val byDay = tasks.groupBy { it.dayDate }
        val completed = tasks.count { it.completed }

        val perfectDays = byDay.values.count { dayTasks ->
            dayTasks.isNotEmpty() && dayTasks.all { it.completed }
        }
        val distinctCategories = tasks.filter { it.completed }.map { it.category }.distinct().size
        val earlyWakeStreak = consecutiveCompletedDays(tasks) {
            normalize(it.text) == normalize(ScheduleAnchor.EARLY_WAKE)
        }
        val sleepCutoffStreak = consecutiveCompletedDays(tasks) {
            normalize(it.text) == normalize(ScheduleAnchor.SLEEP_CUTOFF)
        }
        val sugarFreeDays = distinctCompletedDays(tasks) {
            val t = normalize(it.text)
            t.contains(normalize(ScheduleAnchor.SUGAR_FREE_BREAKFAST)) ||
                t.contains("şekersiz") || t.contains("sekersiz")
        }
        val waterGoalDays = distinctCompletedDays(tasks) {
            normalize(it.text) == normalize(ScheduleAnchor.WATER_GOAL)
        }
        val walkCount = tasks.count {
            it.completed && normalize(it.text) == normalize(ScheduleAnchor.WALK_10MIN)
        }

        return mapOf(
            AchievementMetric.TOTAL_TASKS_COMPLETED to completed.toLong(),
            AchievementMetric.TOTAL_XP to snapshot.totalXp.toLong(),
            AchievementMetric.LONGEST_STREAK_DAYS to snapshot.longestStreakDays.toLong(),
            AchievementMetric.CURRENT_STREAK_DAYS to snapshot.currentStreakDays.toLong(),
            AchievementMetric.FOCUS_SESSIONS_COMPLETED to snapshot.focusSessionsCompleted.toLong(),
            AchievementMetric.EARLY_WAKE_CONSECUTIVE_DAYS to earlyWakeStreak.toLong(),
            AchievementMetric.SUGAR_FREE_DISTINCT_DAYS to sugarFreeDays.toLong(),
            AchievementMetric.WATER_GOAL_DISTINCT_DAYS to waterGoalDays.toLong(),
            AchievementMetric.SLEEP_CUTOFF_CONSECUTIVE_DAYS to sleepCutoffStreak.toLong(),
            AchievementMetric.WALK_TASK_COMPLETIONS to walkCount.toLong(),
            AchievementMetric.JOURNAL_ENTRY_COUNT to snapshot.journalEntryCount.toLong(),
            AchievementMetric.PERFECT_DAYS_COUNT to perfectDays.toLong(),
            AchievementMetric.DISTINCT_CATEGORIES_COMPLETED to distinctCategories.toLong(),
        )
    }

    /**
     * **Dinamik milestone tespiti.**
     *
     * Algoritma:
     *  1) Standart (seed) görevleri ve katalogda bilinen anahtarları dışla.
     *  2) Kalan tüm görevleri (custom) `taskSignature` ile grupla.
     *  3) Her grupta tamamlanma tarihlerini topla; ardışık serileri bul.
     *  4) `MIN_CUSTOM_STREAK` (varsayılan 3) ve üzeri olanlar custom milestone'a yükselir.
     *
     * Sonuç: kullanıcı yeni bir alışkanlık eklediğinde, ona özel "Gitar Ustası" gibi
     * dinamik rozetler üretebilir. Kullanıcı bunu uygulamaya öğretmek zorunda değil.
     */
    private fun detectCustomMilestones(snapshot: AchievementSnapshotInput): List<DetectedCustomMilestone> {
        val seedTexts = ScheduleAnchor.allNormalized()
        val candidates = snapshot.tasks.asSequence()
            .filter { it.completed }
            .filter { normalize(it.text) !in seedTexts }
            .filter { it.text.isNotBlank() }
            .groupBy { normalize(it.text) }
            .filterKeys { it.isNotBlank() && it.length >= 2 }

        val now = snapshot.evaluationDate
        return candidates.mapNotNull { (signature, group) ->
            val dates = group.map { it.dayDate }.distinct().sorted()
            if (dates.size < MIN_OCCURRENCES_TO_TRACK) return@mapNotNull null

            val currentStreak = currentConsecutiveStreak(dates, anchor = now)
            val bestStreak = longestConsecutiveStreak(dates)

            // Sadece minimum eşiği aşanlar gerçek milestone olur; aksi halde sadece "takipte"
            if (bestStreak < MIN_CUSTOM_STREAK) return@mapNotNull null

            DetectedCustomMilestone(
                taskSignature = signature,
                displayTitle = group.first().text.trim().take(MAX_TITLE_LEN),
                currentStreak = currentStreak,
                bestStreak = bestStreak,
                totalOccurrences = dates.size,
                lastSeenAt = dates.last(),
            )
        }.sortedByDescending { it.bestStreak }
    }

    private fun buildTieredAchievement(
        spec: TieredAchievementSpec,
        rawProgress: Long,
        previousTier: BadgeTier,
    ): TieredAchievement {
        val currentTier = BadgeTier.rankUp(BadgeTier.NONE, rawProgress, spec.thresholds)
        val nextThreshold = if (currentTier.isMaxed()) {
            spec.thresholds.diamond
        } else {
            spec.thresholds.requiredFor(currentTier.next())
        }
        val ring = spec.thresholds.ringProgress(currentTier, rawProgress)
        val tierAwarded = if (currentTier.rank > previousTier.rank) currentTier else null
        return TieredAchievement(
            key = spec.key,
            title = spec.title,
            tagline = spec.narrativeFor(currentTier),
            icon = spec.icon,
            category = spec.category,
            metric = spec.metric,
            currentTier = currentTier,
            progressCount = rawProgress,
            nextTierThreshold = nextThreshold,
            ringProgress = ring,
            tierAwarded = tierAwarded,
            isCustom = false,
            thresholds = spec.thresholds,
        )
    }

    private fun buildCustomTieredAchievement(
        milestone: DetectedCustomMilestone,
        previousTier: BadgeTier,
    ): TieredAchievement {
        val thresholds = CustomMilestoneTierThresholds
        val rawProgress = milestone.bestStreak.toLong()
        val currentTier = BadgeTier.rankUp(BadgeTier.NONE, rawProgress, thresholds)
        val nextThreshold = if (currentTier.isMaxed()) {
            thresholds.diamond
        } else {
            thresholds.requiredFor(currentTier.next())
        }
        val ring = thresholds.ringProgress(currentTier, rawProgress)
        val tierAwarded = if (currentTier.rank > previousTier.rank) currentTier else null
        return TieredAchievement(
            key = customMilestoneKey(milestone.taskSignature),
            title = milestone.displayTitle,
            tagline = customNarrative(milestone, currentTier),
            icon = CustomMilestoneIcon,
            category = AchievementCategory.CUSTOM,
            metric = AchievementMetric.CUSTOM_HABIT_STREAK,
            currentTier = currentTier,
            progressCount = rawProgress,
            nextTierThreshold = nextThreshold,
            ringProgress = ring,
            tierAwarded = tierAwarded,
            isCustom = true,
            thresholds = thresholds,
            customSignature = milestone.taskSignature,
        )
    }

    private fun customNarrative(milestone: DetectedCustomMilestone, tier: BadgeTier): String =
        when (tier) {
            BadgeTier.NONE -> "${milestone.displayTitle} alışkanlığını izliyorum."
            BadgeTier.BRONZE -> "İlk seri: ${milestone.displayTitle} 3 gün üst üste!"
            BadgeTier.SILVER -> "Bir haftalık ${milestone.displayTitle} ritmi — yeni alışkanlık doğdu."
            BadgeTier.GOLD -> "${milestone.displayTitle} artık kimliğinin parçası (21+ gün)."
            BadgeTier.PLATINUM -> "Ustalaşma: ${milestone.bestStreak} günlük ${milestone.displayTitle} serisi."
            BadgeTier.DIAMOND -> "${milestone.displayTitle} senin imzan oldu (${milestone.bestStreak} gün)."
        }

    private fun consecutiveCompletedDays(tasks: List<Task>, predicate: (Task) -> Boolean): Int {
        val dates = tasks.filter { it.completed && predicate(it) }
            .map { it.dayDate }
            .distinct()
            .sortedDescending()
        if (dates.isEmpty()) return 0
        var streak = 1
        for (i in 1 until dates.size) {
            if (dates[i - 1].minusDays(1) == dates[i]) streak++ else break
        }
        return streak
    }

    private fun distinctCompletedDays(tasks: List<Task>, predicate: (Task) -> Boolean): Int =
        tasks.filter { it.completed && predicate(it) }
            .map { it.dayDate }
            .distinct()
            .size

    private fun longestConsecutiveStreak(sortedDates: List<LocalDate>): Int {
        if (sortedDates.isEmpty()) return 0
        var best = 1
        var current = 1
        for (i in 1 until sortedDates.size) {
            current = if (sortedDates[i - 1].plusDays(1) == sortedDates[i]) current + 1 else 1
            if (current > best) best = current
        }
        return best
    }

    private fun currentConsecutiveStreak(sortedDates: List<LocalDate>, anchor: LocalDate): Int {
        if (sortedDates.isEmpty()) return 0
        val recent = sortedDates.sortedDescending()
        val gap = java.time.temporal.ChronoUnit.DAYS.between(recent.first(), anchor)
        if (gap > 1) return 0
        var streak = 1
        for (i in 1 until recent.size) {
            if (recent[i - 1].minusDays(1) == recent[i]) streak++ else break
        }
        return streak
    }

    private fun normalize(text: String): String = text.trim().lowercase()

    companion object {
        /** Custom milestone'a "üst üste X gün" minimumu. */
        const val MIN_CUSTOM_STREAK: Int = 3

        /** İlk takibe almak için gereken minimum tekrar (streak değil). */
        const val MIN_OCCURRENCES_TO_TRACK: Int = 2

        const val MAX_TITLE_LEN: Int = 48

        private const val CUSTOM_KEY_PREFIX = "custom:"

        fun customMilestoneKey(signature: String): String = CUSTOM_KEY_PREFIX + signature

        fun isCustomKey(key: String): Boolean = key.startsWith(CUSTOM_KEY_PREFIX)

        /** Custom milestones için "streak günü" tabanlı eşik tablosu. */
        val CustomMilestoneTierThresholds: TierThresholds = TierThresholds(
            bronze = 3,
            silver = 7,
            gold = 21,
            platinum = 60,
            diamond = 150,
        )

        private val CustomMilestoneIcon = Icons.Outlined.AutoAwesome
    }
}

/**
 * Engine'in tüketmesi gereken ham veri yığını.
 * ViewModel bu DTO'yu doldurur — Interactor saf kalır.
 */
data class AchievementSnapshotInput(
    val tasks: List<Task>,
    val totalXp: Int,
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val focusSessionsCompleted: Int,
    val journalEntryCount: Int,
    val evaluationDate: LocalDate = LocalDate.now(),
)

/**
 * Interactor sonucu: hem tier'lı rozet snapshot'ları hem de tespit edilen yeni
 * custom milestone'lar. Repository yan-etkileri (DB yazımı) bunları tüketir.
 */
data class AchievementAnalysisOutput(
    val tieredAchievements: List<TieredAchievement>,
    val detectedCustomMilestones: List<DetectedCustomMilestone>,
)

/**
 * Interactor'un tespit ettiği dinamik alışkanlık. Repository tarafında
 * [com.yusufpolat.target.data.db.CustomMilestoneEntity]'a dönüştürülür.
 */
data class DetectedCustomMilestone(
    val taskSignature: String,
    val displayTitle: String,
    val currentStreak: Int,
    val bestStreak: Int,
    val totalOccurrences: Int,
    val lastSeenAt: LocalDate,
)

/**
 * Bilinen seed görev anchor'ları — Custom milestone tespiti bunları dışlar.
 * (Mevcut [com.yusufpolat.target.data.ScheduleTaskAnchors] ile çakışmayı önlemek
 * adına burada lokal sabit tutuyoruz — engine self-contained.)
 */
private object ScheduleAnchor {
    const val EARLY_WAKE = "05:30 Kalkış & Oda Havalandırma"
    const val SLEEP_CUTOFF = "23:00 Kesin Uyku"
    const val SUGAR_FREE_BREAKFAST = "Şekersiz Beslenme"
    const val WATER_GOAL = "Bol Su Tüketimi"
    const val WALK_10MIN = "10 Dk Yürüyüş"

    fun allNormalized(): Set<String> = setOf(
        EARLY_WAKE, SLEEP_CUTOFF, SUGAR_FREE_BREAKFAST, WATER_GOAL, WALK_10MIN,
    ).map { it.trim().lowercase() }.toSet()
}
