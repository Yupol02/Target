package com.yusufpolat.target.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Kullanıcının her bir başarımı için dayanıklı tier ilerleme satırı.
 *
 * Tasarım kararları:
 *  - [achievementKey] doğal anahtar (örn. `focus_marathon`). Spec değişse bile satır taşınır.
 *  - [currentTier] *wire name* olarak saklanır (BRONZE/SILVER/...); migration güvenli.
 *  - [progressCount] mutlak ilerleme; tier yükseltmeleri tek bir kıyasla yapılabilir.
 *  - [nextTierThreshold] UI'a anında erişim için cache'lenir (DAO sorgusunu sadeleştirir).
 *  - [lastUpdatedTimestamp] son güncelleme; "geçen hafta yapmadığın rozet" gibi
 *    psikolojik nudge'lar için kritik veri.
 *  - [pendingCelebration] tier atladıysa UI'a sıçramamış kutlama varlığını işaret eder.
 */
@Entity(
    tableName = "user_achievements",
    indices = [
        Index(value = ["achievementKey"], unique = true),
        Index(value = ["currentTier"]),
    ],
)
data class UserAchievementEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val achievementKey: String,
    @ColumnInfo(defaultValue = "NONE")
    val currentTier: String = "NONE",
    @ColumnInfo(defaultValue = "0")
    val progressCount: Long = 0L,
    @ColumnInfo(defaultValue = "0")
    val nextTierThreshold: Long = 0L,
    @ColumnInfo(defaultValue = "0")
    val lastUpdatedTimestamp: Long = 0L,
    @ColumnInfo(defaultValue = "0")
    val pendingCelebration: Boolean = false,
    /** Custom milestone'lar bu alanı doldurur — sabit katalog için null. */
    val customLabel: String? = null,
)

/**
 * AchievementAnalystInteractor'un tespit ettiği dinamik (kullanıcı tanımlı) görev
 * alışkanlıkları. Örn: "Gitar Çal" 7 gün üst üste → buraya bir satır düşer ve
 * `user_achievements` tablosuna `custom:<id>` keyle bağlı bir rozet oluşturulur.
 */
@Entity(
    tableName = "custom_milestones",
    indices = [
        Index(value = ["taskSignature"], unique = true),
    ],
)
data class CustomMilestoneEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    /** Normalleştirilmiş görev metni (lowercase + trim) — eşleştirme anahtarı. */
    val taskSignature: String,
    val displayTitle: String,
    val firstDetectedAt: Long,
    val lastSeenAt: Long,
    val currentStreak: Int,
    val bestStreak: Int,
    val totalOccurrences: Int,
)
