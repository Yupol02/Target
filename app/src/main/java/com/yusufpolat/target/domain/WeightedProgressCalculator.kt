package com.yusufpolat.target.domain

import com.yusufpolat.target.data.Task
import kotlin.math.roundToInt

/**
 * Bir gündeki görevlerin ağırlıklı ilerlemesini özetler.
 *
 * `percent` UI'ın ring / linear progress için tükettiği 0–100 değer; eski "tamamlanan / toplam"
 * sayım yerine `Σweight(completed) / Σweight(all)` kullanılır. Hiç görev yoksa veya
 * toplam ağırlık 0 ise yüzde 0 döner (NaN'dan korunma).
 */
data class DayProgress(
    val percent: Int,
    val completedWeight: Float,
    val totalWeight: Float,
    val completedCount: Int,
    val totalCount: Int,
)

object WeightedProgressCalculator {

    fun forDay(tasks: List<Task>): DayProgress {
        if (tasks.isEmpty()) return DayProgress(0, 0f, 0f, 0, 0)
        val totalWeight = tasks.sumOf { it.weight.toDouble() }.toFloat()
        val doneWeight = tasks.filter { it.completed }
            .sumOf { it.weight.toDouble() }.toFloat()
        val percent = if (totalWeight <= 0f) {
            0
        } else {
            ((doneWeight / totalWeight) * 100f).roundToInt().coerceIn(0, 100)
        }
        return DayProgress(
            percent = percent,
            completedWeight = doneWeight,
            totalWeight = totalWeight,
            completedCount = tasks.count { it.completed },
            totalCount = tasks.size,
        )
    }

    /**
     * Görev ağırlığına orantılı XP. Sabit 25 XP yerine min 2, max 30 arasında.
     * 0.05 → 5 XP, 0.22 → 22 XP, 0.25 → 25 XP. Eski davranışla yaklaşık uyumlu kalır.
     */
    fun xpAwardFor(weight: Float): Int =
        (weight.coerceIn(0.01f, 1f) * 100f).roundToInt().coerceIn(2, 30)
}
