package com.yusufpolat.target.gamification

import com.yusufpolat.target.data.repository.AchievementRepository
import javax.inject.Inject

/**
 * Clean Architecture UseCase:
 *  - Sorumluluğu **tek**: yeni bir snapshot ile başarımları senkronize et.
 *  - Domain ↔ Data köprüsü. ViewModel ya da background worker bunu çağırır.
 *
 * Yan etkiler:
 *  - DB'ye yazar (yeni tier'lar, custom milestones).
 *  - Tier yükseltmesi gerçekleştiyse [TierUpgradeResult] döner — UI epic celebration tetikler.
 *
 * Saflık: interactor saf; repository taraflı; UseCase ikisini birleştirir.
 */
class RefreshAchievementsUseCase @Inject constructor(
    private val repository: AchievementRepository,
    private val interactor: AchievementAnalystInteractor,
) {

    suspend operator fun invoke(input: AchievementSnapshotInput): RefreshAchievementsResult {
        val catalogKeys = collectCatalogAndCustomKeys(input)
        val previousTiers = repository.loadCurrentTierMap(catalogKeys)

        val output = interactor.analyze(input, previousTiers)
        repository.commitAnalysis(output)

        val upgrades = output.tieredAchievements
            .filter { it.tierAwarded != null && it.tierAwarded.isUnlocked() }
            .map { TierUpgradeResult(it.key, it.title, it.tierAwarded!!, it.isCustom) }

        return RefreshAchievementsResult(
            snapshot = output.tieredAchievements,
            tierUpgrades = upgrades,
        )
    }

    /**
     * Hem standart katalog hem de bu input'ta tespit edilebilecek olası custom
     * milestone key'lerini önceden topluyoruz — `loadCurrentTierMap` tek sorguda gelsin.
     */
    private fun collectCatalogAndCustomKeys(input: AchievementSnapshotInput): List<String> {
        val catalogKeys = interactor.knownCatalogKeys()
        val customSignatures = input.tasks.asSequence()
            .filter { it.completed }
            .map { it.text.trim().lowercase() }
            .filter { it.isNotBlank() }
            .distinct()
            .map { AchievementAnalystInteractor.customMilestoneKey(it) }
            .toList()
        return catalogKeys + customSignatures
    }
}

/** UseCase çıktısı — UI bunun üzerinden tier kutlamasını tetikler. */
data class RefreshAchievementsResult(
    val snapshot: List<TieredAchievement>,
    val tierUpgrades: List<TierUpgradeResult>,
)

data class TierUpgradeResult(
    val achievementKey: String,
    val title: String,
    val newTier: BadgeTier,
    val isCustom: Boolean,
)
