package com.yusufpolat.target.data

import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Katalog şablonuna göre rozet ilerlemesini uygulama içi metriklerden türetir.
 * (Tam ürün entegrasyonunda her rozet için ayrı sayaç / backend alanı kullanılabilir.)
 */
fun applyLiveBadgeState(
    template: List<Badge>,
    xp: Int,
    streakCount: Int,
    tasks: List<Task>,
    journalEntryCount: Int,
    completedFocusSessions: Int,
): List<Badge> {
    val completed = tasks.count { it.completed }
    val total = tasks.size.coerceAtLeast(1)
    val byDay = tasks.groupBy { it.scheduleDayIndex }
    val perfectDay = byDay.values.any { dayTasks ->
        dayTasks.isNotEmpty() && dayTasks.all { it.completed }
    }
    val bestDayCompletionPercent = byDay.values.maxOfOrNull { dayTasks ->
        if (dayTasks.isEmpty()) 0
        else (dayTasks.count { it.completed } * 100) / dayTasks.size
    } ?: 0
    val maxCompletedInOneDay = byDay.values.maxOfOrNull { day -> day.count { it.completed } } ?: 0
    val distinctCategories = tasks.filter { it.completed }.map { it.category }.distinct().size
    val focusCategoryDone = tasks.any {
        it.completed && (it.category.contains("Odak", ignoreCase = true) || it.category.contains("odak", ignoreCase = true))
    }

    val todayIdx = currentScheduleDayIndexForToday()
    val earlyWakeStreak = consecutiveDaysMatchingTask(tasks, todayIdx) {
        it.text == ScheduleTaskAnchors.EARLY_WAKE
    }
    val sugarFreeDays = distinctScheduleDaysWithCompletedMatch(tasks) {
        it.text.contains(ScheduleTaskAnchors.SUGAR_FREE_BREAKFAST, ignoreCase = true) ||
            it.text.contains("Şekersiz", ignoreCase = true)
    }
    val sabahRoutineStreak = consecutiveDaysCategoryFullyDone(tasks, todayIdx, "Sabah Rutini")
    val sleepCutoffStreak = consecutiveDaysMatchingTask(tasks, todayIdx) {
        it.text == ScheduleTaskAnchors.SLEEP_CUT_OFF
    }
    val waterGoalDays = distinctScheduleDaysWithCompletedMatch(tasks) {
        it.text == ScheduleTaskAnchors.WATER_GOAL
    }
    val walkTaskCompletions = tasks.count {
        it.completed && it.text == ScheduleTaskAnchors.WALK_10MIN
    }

    return template.map { badge ->
        val (progress, unlocked) = badgeProgressForId(
            id = badge.id,
            xp = xp,
            streakCount = streakCount,
            completedTasks = completed,
            totalTasks = total,
            journalEntryCount = journalEntryCount,
            perfectDay = perfectDay,
            bestDayCompletionPercent = bestDayCompletionPercent,
            maxCompletedInOneDay = maxCompletedInOneDay,
            distinctCategoriesCompleted = distinctCategories,
            focusCategoryDone = focusCategoryDone,
            earlyWakeStreak = earlyWakeStreak,
            sugarFreeDays = sugarFreeDays,
            sabahRoutineStreak = sabahRoutineStreak,
            sleepCutoffStreak = sleepCutoffStreak,
            waterGoalDays = waterGoalDays,
            walkTaskCompletions = walkTaskCompletions,
            completedFocusSessions = completedFocusSessions,
        )
        badge.copy(
            progress = progress,
            unlocked = unlocked,
        )
    }
}

@Suppress("MagicNumber")
private fun badgeProgressForId(
    id: Int,
    xp: Int,
    streakCount: Int,
    completedTasks: Int,
    totalTasks: Int,
    journalEntryCount: Int,
    perfectDay: Boolean,
    bestDayCompletionPercent: Int,
    maxCompletedInOneDay: Int,
    distinctCategoriesCompleted: Int,
    focusCategoryDone: Boolean,
    earlyWakeStreak: Int,
    sugarFreeDays: Int,
    sabahRoutineStreak: Int,
    sleepCutoffStreak: Int,
    waterGoalDays: Int,
    walkTaskCompletions: Int,
    completedFocusSessions: Int,
): Pair<Int, Boolean> {
    fun pct(n: Int, d: Int): Int = if (d <= 0) 0 else min(100, (n * 100f / d).roundToInt())

    return when (id) {
        1 -> { // Erken Kalkan — 05:30 kalkış görevi ardışık günler
            val p = pct(earlyWakeStreak, 5)
            p to (p >= 100)
        }
        2 -> { // Demir İrade — farklı günlerde şekersiz beslenme görevi
            val p = pct(sugarFreeDays, 10)
            p to (p >= 100)
        }
        3 -> { // Odak Canavarı — XP ile odak süresi vekili (2000 XP ≈ hedef)
            val p = pct(xp, 2000)
            p to (p >= 100)
        }
        4 -> { // Zen Ustası — 30 gün seri
            val p = pct(streakCount, 30)
            p to (p >= 100)
        }
        5 -> { // Ateş Serisi — 7 gün
            val p = pct(streakCount, 7)
            p to (p >= 100)
        }
        6 -> { // Sabah Ritüeli — tüm Sabah Rutini tam ardışık günler
            val p = pct(sabahRoutineStreak, 14)
            p to (p >= 100)
        }
        7 -> { // Derin Su — «Bol Su Tüketimi» tamamlandığı farklı gün sayısı
            val p = pct(waterGoalDays, 20)
            p to (p >= 100)
        }
        8 -> { // Gece Modu — 23:00 uyku görevi ardışık günler
            val p = pct(sleepCutoffStreak, 10)
            p to (p >= 100)
        }
        9 -> { // Koşucu — «10 Dk Yürüyüş» tamamlanma (hedef 50 ≈ 50 birim)
            val p = pct(walkTaskCompletions, 50)
            p to (p >= 100)
        }
        10 -> { // Pomodoro — tamamlanan odak oturumu sayısı
            val p = pct(completedFocusSessions, 100)
            p to (p >= 100)
        }
        11 -> { // Okuma Kulübü — günlük kayıt
            val p = pct(journalEntryCount, 30)
            p to (p >= 100)
        }
        12 -> { // Meditasyon
            val p = pct(journalEntryCount, 40)
            p to (p >= 100)
        }
        13 -> { // Temiz Tabak — 21 tamamlama
            val p = pct(completedTasks, 21)
            p to (p >= 100)
        }
        14 -> { // Haftalık Plan — 4 hafta ≈ 28 gün seri
            val p = pct(streakCount, 28)
            p to (p >= 100)
        }
        15 -> { // Trend Yukarı
            val p = pct(xp, 800)
            p to (p >= 100)
        }
        16 -> { // Dikkat Dağıtan Yok — odak kategorisinde tamamlama
            val p = if (focusCategoryDone) 100 else 0
            p to focusCategoryDone
        }
        17 -> { // Doğa Molası — «10 Dk Yürüyüş» 10 kez
            val p = pct(walkTaskCompletions, 10)
            p to (p >= 100)
        }
        18 -> { // Günlük Yansıma
            val p = pct(journalEntryCount, 60)
            p to (p >= 100)
        }
        19 -> { // Şimşek Başlat — tek günde 8 görev
            val p = if (maxCompletedInOneDay >= 8) 100 else pct(maxCompletedInOneDay, 8)
            p to (maxCompletedInOneDay >= 8)
        }
        20 -> { // İkinci Beyin — 14 gün
            val p = pct(streakCount, 14)
            p to (p >= 100)
        }
        21 -> { // Kupa Köşesi — genel tamamlanma
            val p = pct(completedTasks, 80)
            p to (p >= 100)
        }
        22 -> { // Gece Kuşu — 7 gün
            val p = pct(streakCount, 7)
            p to (p >= 100)
        }
        23 -> { // Kafe Çalışması — odak XP
            val p = pct(xp, 1500)
            p to (p >= 100)
        }
        24 -> { // Roket — 100 görev
            val p = pct(completedTasks, 100)
            p to (p >= 100)
        }
        25 -> { // Tam İsabet — en az bir gün %100
            val p = if (perfectDay) 100 else bestDayCompletionPercent.coerceIn(0, 99)
            p to perfectDay
        }
        26 -> { // Kendine Yıldız — günlük
            val p = pct(journalEntryCount, 30)
            p to (p >= 100)
        }
        27 -> { // Öz Gelişim — 5 kategori
            val p = pct(distinctCategoriesCompleted, 5)
            p to (distinctCategoriesCompleted >= 5)
        }
        else -> 0 to false
    }
}
