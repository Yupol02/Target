package com.yusufpolat.target.data.repository

import com.yusufpolat.target.data.db.CustomMilestoneDao
import com.yusufpolat.target.data.db.CustomMilestoneEntity
import com.yusufpolat.target.data.db.UserAchievementDao
import com.yusufpolat.target.data.db.UserAchievementEntity
import com.yusufpolat.target.gamification.AchievementAnalysisOutput
import com.yusufpolat.target.gamification.AchievementAnalystInteractor
import com.yusufpolat.target.gamification.BadgeTier
import com.yusufpolat.target.gamification.DetectedCustomMilestone
import com.yusufpolat.target.gamification.TieredAchievement
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.ZoneOffset
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Procedural Gamification Engine'in dış-dünya temas yüzeyi.
 *
 *  - Repository hem **okuyucu** (StateFlow), hem de yan-etki sahibidir
 *    ([commitAnalysis] interactor çıktısını DB'ye işler).
 *  - DB seviyesinde tek bir transaction ile tier yükseltme + custom milestone
 *    güncellemesi yapılır → race-condition yok.
 */
interface AchievementRepository {

    /**
     * Persist edilmiş [TieredAchievement] snapshot'ları + custom milestones.
     * UI bu Flow'u dinleyerek anında tier ve ilerleme güncellemelerini görür.
     */
    val achievements: Flow<List<UserAchievementEntity>>
    val customMilestones: Flow<List<CustomMilestoneEntity>>

    /**
     * Anahtarlardan mevcut tier haritasını döner — interactor analize başlarken
     * "önceki durum" referansı olarak kullanır (tier yükseltmeyi tespit etmek için).
     */
    suspend fun loadCurrentTierMap(keys: List<String>): Map<String, BadgeTier>

    /** Yeni snapshot'ları işler ve gerekli celebration flaglerini set eder. */
    suspend fun commitAnalysis(output: AchievementAnalysisOutput)

    /** Bir rozet UI'da kutlandı; flag'i temizle. */
    suspend fun consumeCelebration(key: String)
}

@Singleton
class AchievementRepositoryImpl @Inject constructor(
    private val achievementDao: UserAchievementDao,
    private val customDao: CustomMilestoneDao,
) : AchievementRepository {

    override val achievements: Flow<List<UserAchievementEntity>> =
        achievementDao.observeAll()

    override val customMilestones: Flow<List<CustomMilestoneEntity>> =
        customDao.observeAll()

    override suspend fun loadCurrentTierMap(keys: List<String>): Map<String, BadgeTier> {
        if (keys.isEmpty()) return emptyMap()
        return achievementDao.getByKeys(keys).associate { it.achievementKey to BadgeTier.fromWire(it.currentTier) }
    }

    override suspend fun commitAnalysis(output: AchievementAnalysisOutput) {
        val now = System.currentTimeMillis()
        val existing = achievementDao.getByKeys(output.tieredAchievements.map { it.key })
            .associateBy { it.achievementKey }

        val updates = output.tieredAchievements.map { tiered ->
            val prev = existing[tiered.key]
            val celebrate = tiered.tierAwarded != null && tiered.tierAwarded.isUnlocked()
            UserAchievementEntity(
                id = prev?.id ?: 0L,
                achievementKey = tiered.key,
                currentTier = tiered.currentTier.wireName,
                progressCount = tiered.progressCount,
                nextTierThreshold = tiered.nextTierThreshold,
                lastUpdatedTimestamp = now,
                pendingCelebration = prev?.pendingCelebration == true || celebrate,
                customLabel = if (tiered.isCustom) tiered.title else null,
            )
        }
        achievementDao.applyBatch(updates)

        val customEntities = output.detectedCustomMilestones.map { it.toEntityMergedWith(customDao.getBySignature(it.taskSignature)) }
        if (customEntities.isNotEmpty()) {
            customDao.upsertAll(customEntities)
        }
    }

    override suspend fun consumeCelebration(key: String) {
        achievementDao.consumeCelebration(key)
    }
}

/**
 * UI tarafının kolay tüketmesi için combined view'u kuran helper Flow.
 * (Repository'nin doğrudan parçası değil — opsiyonel composition.)
 */
fun AchievementRepository.observeWithCustomMilestones(): Flow<AchievementsSnapshot> =
    combine(achievements, customMilestones) { a, c -> AchievementsSnapshot(a, c) }
        .map { it }

data class AchievementsSnapshot(
    val achievements: List<UserAchievementEntity>,
    val customMilestones: List<CustomMilestoneEntity>,
)

private fun DetectedCustomMilestone.toEntityMergedWith(prev: CustomMilestoneEntity?): CustomMilestoneEntity {
    val now = System.currentTimeMillis()
    val firstDetected = prev?.firstDetectedAt ?: now
    val bestEver = maxOf(prev?.bestStreak ?: 0, bestStreak)
    val lastSeenEpoch = lastSeenAt.atStartOfDay().toEpochSecond(ZoneOffset.UTC) * 1000L
    return CustomMilestoneEntity(
        id = prev?.id ?: 0L,
        taskSignature = taskSignature,
        displayTitle = displayTitle,
        firstDetectedAt = firstDetected,
        lastSeenAt = lastSeenEpoch,
        currentStreak = currentStreak,
        bestStreak = bestEver,
        totalOccurrences = totalOccurrences,
    )
}
