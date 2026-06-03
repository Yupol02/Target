package com.yusufpolat.target.domain.analytics

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Tek hücre — bir (gün × zaman dilimi) kesişiminin yoğunlaştırılmış davranış imzası.
 *
 * [completionRate] ağırlıklı tamamlanma (0..1). Hücreyi rendere ederken yeşilden
 * turuncu/kırmızıya geçişte kullanılan yegâne sayı budur.
 *
 * [resistanceScore] 1 - completionRate; ısı haritasında "kaçma alanları" için.
 * [taskCount] 0 ise hücre boş ("nötr") rengiyle çizilir.
 */
data class HeatmapCell(
    val dayOfWeek: DayOfWeek,
    val bucket: TimeOfDayBucket,
    val completionRate: Float,
    val resistanceScore: Float,
    val taskCount: Int,
    val completedCount: Int,
    val totalWeight: Float,
    val completedWeight: Float,
) {
    val hasData: Boolean get() = taskCount > 0
}

/**
 * Bir hafta × zaman dilimi matrisi. UI tarafı [bestCellKey] / [worstCellKey] ile
 * "Haftanın Zirvesi" ve "Direnç Noktası" işaretlerini efor harcamadan çiziyor.
 */
data class ResistanceHeatmap(
    val cells: List<HeatmapCell>,
    val rangeStart: LocalDate,
    val rangeEnd: LocalDate,
    val totalTasks: Int,
    val averageCompletion: Float,
) {
    /** Performans zirvesi — yalnızca veri içeren hücreler arasında. */
    val bestCell: HeatmapCell? = cells.filter { it.hasData }.maxByOrNull { it.completionRate }

    /** En yüksek dirençli (en düşük tamamlanma) — minimum 2 görev koşulu var ki tek görevde yargılamayalım. */
    val worstCell: HeatmapCell? = cells.filter { it.hasData && it.taskCount >= 2 }
        .minByOrNull { it.completionRate }

    fun cell(day: DayOfWeek, bucket: TimeOfDayBucket): HeatmapCell? =
        cells.firstOrNull { it.dayOfWeek == day && it.bucket == bucket }
}

/**
 * "X kategorisi %80+ bittiğinde Y kategorisi ne kadar daha başarılı oluyor?" sorusunun
 * matematiksel cevabı.
 *
 * - [pearson] Klasik Pearson korelasyon katsayısı (-1..+1).
 * - [conditionalUplift] X yüksekken Y ortalama tamamlanmasının, X düşükken'e göre yüzde puan farkı.
 *   Bu UI'da öne çıkardığımız "insan dilinden" göstergedir.
 * - [observations] Beraber gözlemlenen gün sayısı (X ve Y ikisinin de tanımlı olduğu).
 */
data class CategoryCorrelation(
    val sourceCategory: String,
    val targetCategory: String,
    val pearson: Float,
    val conditionalUplift: Float,
    val observations: Int,
    val sourceHighDays: Int,
    val sourceLowDays: Int,
) {
    /** Mutlak büyüklük: hangi bağıntıların öne çıkacağını sıralamak için. */
    val strength: Float get() = kotlin.math.abs(pearson)

    val direction: Direction get() = when {
        conditionalUplift >= 12f -> Direction.AMPLIFIES
        conditionalUplift <= -12f -> Direction.SUPPRESSES
        else -> Direction.NEUTRAL
    }

    enum class Direction { AMPLIFIES, SUPPRESSES, NEUTRAL }
}

/**
 * Kullanıcının enerji eğrisinin durumu. UI'da banner / mikro-animasyon
 * sürücüsü olarak kullanılır; aynı anda yalnızca bir tanesi aktiftir.
 *
 * - [Idle]: Yeterli veri yok ya da nötr.
 * - [Momentum]: 4+ ardışık gün ≥%90 tamamlanma. [streakDays] = ardışık gün sayısı.
 * - [Burnout]: Son 3 günde belirgin düşüş trendi. [dropPoints] = son 3 ortalamanın
 *   önceki 3 ortalamadan kaç puan düşük olduğu.
 */
sealed class MomentumState {
    data object Idle : MomentumState()
    data class Momentum(val streakDays: Int, val averagePercent: Int) : MomentumState()
    data class Burnout(val dropPoints: Int, val recentAveragePercent: Int) : MomentumState()
}

/**
 * Tek atışta UI'a giden tüm gelişmiş analiz çıktısı. ViewModel bunu
 * `Default` dispatcher'da hesaplayıp StateFlow olarak yayınlar.
 */
data class AdvancedAnalyticsState(
    val heatmap: ResistanceHeatmap,
    val correlations: List<CategoryCorrelation>,
    val momentum: MomentumState,
    val isReady: Boolean,
) {
    companion object {
        val Empty: AdvancedAnalyticsState = AdvancedAnalyticsState(
            heatmap = ResistanceHeatmap(
                cells = emptyList(),
                rangeStart = LocalDate.now(),
                rangeEnd = LocalDate.now(),
                totalTasks = 0,
                averageCompletion = 0f,
            ),
            correlations = emptyList(),
            momentum = MomentumState.Idle,
            isReady = false,
        )
    }
}
