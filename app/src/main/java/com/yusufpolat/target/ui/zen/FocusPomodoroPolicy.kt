package com.yusufpolat.target.ui.zen

/**
 * Pomodoro döngüsü kuralları: tek kullanıcı yüzeyinde "mola" süresi;
 * her 4 tamamlanan odak sonrası otomatik uzun mola.
 */
object FocusPomodoroPolicy {

    /** Kısa moladan türetilen uzun mola (ayar panelinde ayrı seçim yok). */
    fun longBreakMinutesFromShort(shortMinutes: Int): Int =
        (shortMinutes * 3).coerceIn(10, 30)

    fun isLongBreakCycle(pomodorosCompletedToday: Int): Boolean =
        pomodorosCompletedToday > 0 && pomodorosCompletedToday % 4 == 0

    fun breakMinutesForPhase(
        phase: FocusSessionPhase,
        pomodorosCompletedToday: Int,
        shortBreakMinutes: Int,
        longBreakMinutes: Int,
    ): Int = when (phase) {
        FocusSessionPhase.WORK -> shortBreakMinutes
        FocusSessionPhase.BREAK ->
            if (isLongBreakCycle(pomodorosCompletedToday)) longBreakMinutes else shortBreakMinutes
    }

    /** Mola fazındayken gösterilecek seans numarası (1..4). */
    fun sessionInCycle(phase: FocusSessionPhase, pomodorosCompletedToday: Int): Int = when (phase) {
        FocusSessionPhase.WORK -> (pomodorosCompletedToday % 4) + 1
        FocusSessionPhase.BREAK -> {
            val completed = pomodorosCompletedToday.coerceAtLeast(1)
            val mod = completed % 4
            if (mod == 0) 4 else mod
        }
    }

    fun phaseStatusLabel(phase: FocusSessionPhase, pomodorosCompletedToday: Int): String = when (phase) {
        FocusSessionPhase.WORK -> "Odak modu"
        FocusSessionPhase.BREAK ->
            if (isLongBreakCycle(pomodorosCompletedToday.coerceAtLeast(1))) {
                "Uzun mola · 4. seans tamamlandı"
            } else {
                "Mola"
            }
    }
}
