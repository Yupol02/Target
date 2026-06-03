package com.yusufpolat.target.data

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import java.time.LocalDate

/**
 * UI katmanının bildiği görev modeli. Room katmanındaki [com.yusufpolat.target.data.db.TaskEntity]
 * ile mapper üzerinden köprülenir. [weight] görevlerin günlük ilerlemeye etkisini belirler
 * (0.01–1.0). Eski 1.0 = eşit ağırlık davranışına geri dönmek için hepsi 0.05f varsayılır.
 *
 * [entityId] Room'daki gerçek Long birincil anahtardır; CRUD işlemleri buna referans verir.
 * [id] (Int) ise badge/analiz katmanının geriye uyumlu kullanımı için elde edilir.
 */
data class Task(
    val id: Int,
    val entityId: Long = 0L,
    val scheduleDayIndex: Int,
    val dayDate: LocalDate = scheduleDayToLocalDateLenient(scheduleDayIndex),
    val category: String,
    val text: String,
    val time: String? = null,
    val completed: Boolean,
    val weight: Float = DEFAULT_TASK_WEIGHT,
)

/** Yeni görev için varsayılan ağırlık — sabah rutini elemanı seviyesi. */
const val DEFAULT_TASK_WEIGHT: Float = 0.05f

/**
 * Tek bir takvim günü chip'i için UI modeli.
 *
 * - [date] gerçek takvim tarihi (filtreleme buradan yapılır).
 * - [scheduleDayIndex] eski analiz/badge altyapısının kullandığı 0..44 aralığı;
 *   dinamik timeline kullanıldığında program penceresi dışındaki günler için -1
 *   olabilir. Yeni Plan ekranı bu değere değil [date]'e dayanır.
 * - [dateLabel] kısa tarih etiketi (örn. "25 May").
 * - [shortLabel] kısa gün adı (örn. "Pzt").
 * - [isToday] bugünü vurgulamak için.
 */
data class TimelineDay(
    val date: LocalDate,
    val scheduleDayIndex: Int,
    val dateLabel: String,
    val shortLabel: String,
    val isToday: Boolean = false,
)

data class WeeklyData(
    val day: String,
    val valPercent: Int,
    val active: Boolean = false,
)

/** Seçili haftaya göre verimlilik grafiği ve özet metrikleri. */
data class WeekAnalytics(
    val weeklyBars: List<WeeklyData>,
    /** Seçili takvim haftasında (Pzt–Paz) gün başına ortalama tamamlanma. */
    val weekAveragePercent: Int,
    /** Zaman çizelgesinde seçilen program gününün tamamlanma yüzdesi. */
    val selectedDayPercent: Int,
    val weekDateRangeLabel: String,
    val completedInWeek: Int,
    val totalInWeek: Int,
    /** Zaman çizelgesindeki güne göre hafta kaydırması (0 = o günün haftası). */
    val weekOffset: Int,
    val canGoToPreviousWeek: Boolean,
    val canGoToNextWeek: Boolean,
    /** Hemen önceki takvim haftasının ortalama puanı (veri yoksa null). */
    val priorWeekAveragePercent: Int?,
    /** Önceki haftaya göre fark: bu hafta ortalaması − önceki hafta ortalaması. */
    val weekOverWeekDelta: Int?,
)

/** Rozet koleksiyonunda filtreleme ve gruplama için kullanılır. */
enum class BadgeCategory {
    ROUTINE,
    FOCUS,
    HEALTH,
    MIND,
    MILESTONE,
}

data class Badge(
    val id: Int,
    val title: String,
    val desc: String,
    val icon: ImageVector,
    val unlocked: Boolean,
    val progress: Int,
    val color: Color,
    val bg: Color,
    val category: BadgeCategory = BadgeCategory.MILESTONE,
)

data class CategoryConfig(
    val icon: ImageVector,
    val color: Color,
    val bg: Color,
    val border: Color,
)
