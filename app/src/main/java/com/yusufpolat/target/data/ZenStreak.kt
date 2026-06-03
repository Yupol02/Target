package com.yusufpolat.target.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Takvim gününe göre seri: ardışık günlerde en az bir görev tamamlanınca artar;
 * son aktiviteden 2+ gün geçince ekranda 0 gösterilir.
 */
object ZenStreak {

    /**
     * Bugün bir tamamlama kaydı yapıldığında yeni seri ve son aktivite günü.
     * Aynı gün içinde ikinci tamamlama seriyi değiştirmez.
     */
    fun afterActivity(today: LocalDate, lastActivity: LocalDate?, currentStreak: Int): Pair<Int, LocalDate> {
        val base = currentStreak.coerceAtLeast(0)
        return when {
            lastActivity == null -> 1 to today
            lastActivity == today -> base to today
            else -> {
                val gap = ChronoUnit.DAYS.between(lastActivity, today)
                when {
                    gap == 1L -> (base + 1) to today
                    else -> 1 to today
                }
            }
        }
    }

    /** Üst başlıkta gösterilecek değer (dün veya bugün aktivite varsa saklanan seri, yoksa 0). */
    fun streakForDisplay(today: LocalDate, lastActivity: LocalDate?, storedStreak: Int): Int {
        if (lastActivity == null) return 0
        val gap = ChronoUnit.DAYS.between(lastActivity, today)
        return when {
            gap <= 1L -> storedStreak.coerceAtLeast(0)
            else -> 0
        }
    }
}
