package com.yusufpolat.target.data

/**
 * Bugünün program gün indeksi (takvimde bugün yoksa 0).
 */
fun currentScheduleDayIndexForToday(): Int {
    val timeline = buildTimelineDays()
    val i = timeline.indexOfFirst { it.isToday }
    return if (i >= 0) i else 0
}

/**
 * Seçilen günden geriye doğru, [predicate] ile eşleşen görev ardışık kaç gün tamamlanmış.
 */
fun consecutiveDaysMatchingTask(
    tasks: List<Task>,
    todayIdx: Int,
    predicate: (Task) -> Boolean,
): Int {
    var streak = 0
    for (d in todayIdx downTo 0) {
        val t = tasks.filter { it.scheduleDayIndex == d }.find(predicate)
        if (t != null && t.completed) streak++ else break
    }
    return streak
}

/**
 * [category] altındaki tüm görevlerin o gün tamamlandığı ardışık gün sayısı.
 */
fun consecutiveDaysCategoryFullyDone(
    tasks: List<Task>,
    todayIdx: Int,
    category: String,
): Int {
    var streak = 0
    for (d in todayIdx downTo 0) {
        val day = tasks.filter { it.scheduleDayIndex == d && it.category == category }
        if (day.isEmpty()) break
        if (day.all { it.completed }) streak++ else break
    }
    return streak
}

/**
 * Belirli bir görevin tamamlandığı farklı program günü sayısı (ör. şekersiz gün biriktirme).
 */
fun distinctScheduleDaysWithCompletedMatch(
    tasks: List<Task>,
    predicate: (Task) -> Boolean,
): Int =
    tasks.filter { it.completed && predicate(it) }
        .map { it.scheduleDayIndex }
        .distinct()
        .count()
