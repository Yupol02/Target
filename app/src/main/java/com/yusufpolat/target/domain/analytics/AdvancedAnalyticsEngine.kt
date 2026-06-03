package com.yusufpolat.target.domain.analytics

import com.yusufpolat.target.data.Task
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Gelişmiş davranışsal analiz çekirdeği. Saf, deterministik, yan etkisiz —
 * tek girdi: program görevleri. Tek çıktı: [AdvancedAnalyticsState].
 *
 * Mimari kararlar:
 * 1. Hesaplamalar UI thread'i bloke etmesin diye motor `Dispatchers.Default`
 *    altında çağrılır (bkz. ViewModel `flowOn`). Burada coroutine yok — saf fonksiyon.
 * 2. Tüm matematik on-device ve deterministik (Pearson + koşullu ortalama uplift).
 *    Dış API yok, LLM yok, eğitim verisi yok.
 * 3. Görev kümesi büyüse de O(N · K) — N: görev sayısı, K: kategori (~7).
 *
 * Kategori sırası (sourceCategory → targetCategory) gün içi kronolojiyi takip eder;
 * "zincirleme etki" yalnızca kronolojik ileri yönde ölçülür çünkü "Mental Temizlik"
 * sabah rutinine zaman makinesi olamaz.
 */
object AdvancedAnalyticsEngine {

    private val dayChain: List<String> = listOf(
        "Sabah Rutini",
        "Sabah Odak",
        "Öğle Uygulama",
        "Fiziksel Disiplin",
        "Akşam Üstü",
        "Mental Temizlik",
        "Kültürel Kapanış",
    )

    private const val MOMENTUM_THRESHOLD: Int = 90
    private const val MOMENTUM_MIN_DAYS: Int = 4
    private const val BURNOUT_DROP_THRESHOLD_POINTS: Int = 18
    private const val BURNOUT_WINDOW_DAYS: Int = 3
    private const val CORRELATION_HIGH_THRESHOLD: Float = 0.80f
    private const val CORRELATION_MIN_OBSERVATIONS: Int = 4
    private const val CORRELATION_MIN_STRENGTH: Float = 0.18f

    fun compute(
        tasks: List<Task>,
        today: LocalDate = LocalDate.now(),
    ): AdvancedAnalyticsState {
        if (tasks.isEmpty()) return AdvancedAnalyticsState.Empty

        val byDate: Map<LocalDate, List<Task>> = tasks.groupBy { it.dayDate }

        val heatmap = buildResistanceHeatmap(byDate)
        val correlations = computeCategoryCorrelations(byDate)
        val momentum = detectMomentumOrBurnout(byDate, today)

        return AdvancedAnalyticsState(
            heatmap = heatmap,
            correlations = correlations,
            momentum = momentum,
            isReady = true,
        )
    }

    // ------------------------------------------------------------------
    // 1) Time / Resistance Heatmap
    // ------------------------------------------------------------------

    private fun buildResistanceHeatmap(byDate: Map<LocalDate, List<Task>>): ResistanceHeatmap {
        if (byDate.isEmpty()) return AdvancedAnalyticsState.Empty.heatmap

        // (DayOfWeek × TimeOfDayBucket) hücresine ağırlıklı toplam.
        data class Acc(
            var total: Int = 0,
            var done: Int = 0,
            var totalWeight: Float = 0f,
            var doneWeight: Float = 0f,
        )

        val accumulator: MutableMap<Pair<DayOfWeek, TimeOfDayBucket>, Acc> = HashMap()

        for ((date, dayTasks) in byDate) {
            val dow = date.dayOfWeek
            for (t in dayTasks) {
                val bucket = t.resolveTimeBucket()
                val acc = accumulator.getOrPut(dow to bucket) { Acc() }
                acc.total += 1
                acc.totalWeight += t.weight
                if (t.completed) {
                    acc.done += 1
                    acc.doneWeight += t.weight
                }
            }
        }

        val cells = mutableListOf<HeatmapCell>()
        for (dow in DayOfWeek.values()) {
            for (bucket in TimeOfDayBucket.values()) {
                val acc = accumulator[dow to bucket]
                if (acc == null) {
                    cells += HeatmapCell(
                        dayOfWeek = dow,
                        bucket = bucket,
                        completionRate = 0f,
                        resistanceScore = 0f,
                        taskCount = 0,
                        completedCount = 0,
                        totalWeight = 0f,
                        completedWeight = 0f,
                    )
                } else {
                    val rate = if (acc.totalWeight > 0f) {
                        (acc.doneWeight / acc.totalWeight).coerceIn(0f, 1f)
                    } else 0f
                    cells += HeatmapCell(
                        dayOfWeek = dow,
                        bucket = bucket,
                        completionRate = rate,
                        resistanceScore = (1f - rate).coerceIn(0f, 1f),
                        taskCount = acc.total,
                        completedCount = acc.done,
                        totalWeight = acc.totalWeight,
                        completedWeight = acc.doneWeight,
                    )
                }
            }
        }

        val totalTasks = accumulator.values.sumOf { it.total }
        val dataCells = cells.filter { it.hasData }
        val avgCompletion = if (totalTasks == 0 || dataCells.isEmpty()) {
            0f
        } else {
            dataCells.map { it.completionRate }.average().toFloat()
        }

        val rangeStart = byDate.keys.min()
        val rangeEnd = byDate.keys.max()

        return ResistanceHeatmap(
            cells = cells,
            rangeStart = rangeStart,
            rangeEnd = rangeEnd,
            totalTasks = totalTasks,
            averageCompletion = avgCompletion,
        )
    }

    // ------------------------------------------------------------------
    // 2) Cross-Category Correlation
    // ------------------------------------------------------------------

    private fun computeCategoryCorrelations(
        byDate: Map<LocalDate, List<Task>>,
    ): List<CategoryCorrelation> {
        if (byDate.isEmpty()) return emptyList()

        // Her gün için kategori-bazlı tamamlanma oranını (0..1) saklarız.
        val perDayPerCat: Map<LocalDate, Map<String, Float>> = byDate.mapValues { (_, dayTasks) ->
            dayTasks.groupBy { it.category }.mapValues { (_, list) ->
                if (list.isEmpty()) 0f
                else list.count { it.completed }.toFloat() / list.size
            }
        }

        val results = mutableListOf<CategoryCorrelation>()

        for (i in dayChain.indices) {
            for (j in i + 1 until dayChain.size) {
                val src = dayChain[i]
                val tgt = dayChain[j]

                val pairs = perDayPerCat.values.mapNotNull { dayMap ->
                    val a = dayMap[src]
                    val b = dayMap[tgt]
                    if (a != null && b != null) a to b else null
                }
                if (pairs.size < CORRELATION_MIN_OBSERVATIONS) continue

                val pearson = pearsonCorrelation(pairs)

                // Koşullu uplift: src ≥ %80 olduğunda tgt ortalaması, src < %80'e göre ne kadar değişiyor.
                val highDays = pairs.filter { it.first >= CORRELATION_HIGH_THRESHOLD }
                val lowDays = pairs.filter { it.first < CORRELATION_HIGH_THRESHOLD }
                val highMean = if (highDays.isNotEmpty()) highDays.map { it.second }.average() else Double.NaN
                val lowMean = if (lowDays.isNotEmpty()) lowDays.map { it.second }.average() else Double.NaN
                val uplift: Float = when {
                    highMean.isNaN() || lowMean.isNaN() -> 0f
                    else -> ((highMean - lowMean) * 100.0).toFloat()
                }

                if (abs(pearson) < CORRELATION_MIN_STRENGTH && abs(uplift) < 8f) continue

                results += CategoryCorrelation(
                    sourceCategory = src,
                    targetCategory = tgt,
                    pearson = pearson,
                    conditionalUplift = uplift,
                    observations = pairs.size,
                    sourceHighDays = highDays.size,
                    sourceLowDays = lowDays.size,
                )
            }
        }

        // En etkileyici 6 ilişki yeter — UI'ın zihinsel yükü düşsün.
        return results
            .sortedByDescending { kotlin.math.max(it.strength, abs(it.conditionalUplift) / 100f) }
            .take(6)
    }

    private fun pearsonCorrelation(pairs: List<Pair<Float, Float>>): Float {
        if (pairs.size < 2) return 0f
        val n = pairs.size
        val meanX = pairs.sumOf { it.first.toDouble() } / n
        val meanY = pairs.sumOf { it.second.toDouble() } / n
        var num = 0.0
        var denomX = 0.0
        var denomY = 0.0
        for ((x, y) in pairs) {
            val dx = x - meanX
            val dy = y - meanY
            num += dx * dy
            denomX += dx * dx
            denomY += dy * dy
        }
        val denom = sqrt(denomX * denomY)
        if (denom <= 1e-9) return 0f
        return (num / denom).toFloat().coerceIn(-1f, 1f)
    }

    // ------------------------------------------------------------------
    // 3) Momentum / Burnout Detection
    // ------------------------------------------------------------------

    private fun detectMomentumOrBurnout(
        byDate: Map<LocalDate, List<Task>>,
        today: LocalDate,
    ): MomentumState {
        if (byDate.isEmpty()) return MomentumState.Idle

        // Tarih sıralı dolu günler (görev tanımlı olanlar). Bugün dahil ya da öncesi.
        val orderedDays: List<Pair<LocalDate, Int>> = byDate.entries
            .filter { (date, list) -> list.isNotEmpty() && !date.isAfter(today) }
            .sortedBy { it.key }
            .map { (date, list) ->
                val pct = (100f * list.count { it.completed } / list.size).roundToInt()
                date to pct
            }

        if (orderedDays.size < BURNOUT_WINDOW_DAYS) return MomentumState.Idle

        // -- Momentum: bugünden geriye doğru ardışık gün ≥ %90.
        var streak = 0
        for (i in orderedDays.indices.reversed()) {
            if (orderedDays[i].second >= MOMENTUM_THRESHOLD) streak += 1 else break
        }
        if (streak >= MOMENTUM_MIN_DAYS) {
            val tail = orderedDays.takeLast(streak).map { it.second }
            return MomentumState.Momentum(
                streakDays = streak,
                averagePercent = tail.average().roundToInt(),
            )
        }

        // -- Burnout: son 3 günün ortalaması, ondan önceki 3 günün ortalamasına göre belirgin düşüş.
        if (orderedDays.size < BURNOUT_WINDOW_DAYS * 2) return MomentumState.Idle
        val last3 = orderedDays.takeLast(BURNOUT_WINDOW_DAYS).map { it.second }
        val prev3 = orderedDays
            .dropLast(BURNOUT_WINDOW_DAYS)
            .takeLast(BURNOUT_WINDOW_DAYS)
            .map { it.second }

        val recentAvg = last3.average().roundToInt()
        val previousAvg = prev3.average().roundToInt()
        val drop = previousAvg - recentAvg

        // "Dik düşüş" → 1) ortalama farkı yeterli, 2) son 3 gün de düşüş yönünde monoton (sıkı değil — son < orta < ön ya da en az son < ön).
        val monotonicDecline = last3.zipWithNext().count { it.first > it.second } >= 1 &&
            last3.first() > last3.last()

        if (drop >= BURNOUT_DROP_THRESHOLD_POINTS && monotonicDecline) {
            return MomentumState.Burnout(
                dropPoints = drop,
                recentAveragePercent = recentAvg,
            )
        }

        return MomentumState.Idle
    }
}
