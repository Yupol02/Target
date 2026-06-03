package com.yusufpolat.target.ui.zen

import com.yusufpolat.target.data.Task
import com.yusufpolat.target.data.findTaskForFocusSession
import java.time.LocalDate

/**
 * Uygulama tek aktiviteli Compose yapısında sekme geçişlerini state ile yönetir;
 * Pomodoro (odak) ekranı ise tam ekran overlay olarak [ZenUiState.focusTask] ile açılır.
 * Jetpack [androidx.navigation.NavController] rotaları burada sabit olarak tanımlanır —
 * ViewModel ve alt bar aynı sözleşmeyi kullanır.
 */
object ZenRoutes {
    const val PLAN = "plan"
    const val ANALIZ = "analiz"
    const val GUNLUK = "gunluk"
    const val ROZETLER = "rozetler"
    /** Alt navigasyon: Pomodoro tam ekran (sekme değil). */
    const val FOCUS = "focus"
    /** [FOCUS] ile aynı hedef; test ve harici çağrılar için alias. */
    const val POMODORO = "pomodoro"

    val bottomNavTabs = setOf(PLAN, ANALIZ, GUNLUK, ROZETLER)
    val pomodoroRoutes = setOf(FOCUS, POMODORO)
}

/** Veritabanında karşılığı olmayan serbest odak görevi. */
internal const val FREE_FOCUS_TASK_ID = -1

fun freeFocusTaskFor(date: LocalDate): Task = Task(
    id = FREE_FOCUS_TASK_ID,
    entityId = 0L,
    scheduleDayIndex = -1,
    dayDate = date,
    category = "Genel",
    text = "Serbest odak",
    completed = true,
)

fun isFreeFocusTask(task: Task): Boolean = task.id == FREE_FOCUS_TASK_ID

fun resolveFocusSessionTask(
    allTasks: List<Task>,
    selectedDate: LocalDate,
): Task {
    val dayTasks = allTasks.filter { it.dayDate == selectedDate }
    findTaskForFocusSession(dayTasks)?.let { return it }
    findTaskForFocusSession(allTasks)?.let { return it }
    return freeFocusTaskFor(selectedDate)
}

fun isPomodoroRoute(route: String): Boolean = route in ZenRoutes.pomodoroRoutes
