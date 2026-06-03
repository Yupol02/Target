package com.yusufpolat.target.ui.zen

import com.yusufpolat.target.data.Task
import com.yusufpolat.target.data.scheduleDayIndexForDateOrNegative
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FocusNavigationTest {

    private val date = LocalDate.of(2026, 6, 1)

    @Test
    fun `resolve uses selected day task first`() {
        val dayTask = sampleTask(id = 1, date = date, category = "Sabah Odak", completed = false)
        val otherDay = sampleTask(id = 2, date = date.plusDays(1), category = "Sabah Odak", completed = false)
        val resolved = resolveFocusSessionTask(listOf(otherDay, dayTask), date)
        assertEquals(dayTask, resolved)
    }

    @Test
    fun `resolve falls back to any day when selected day empty`() {
        val otherDay = sampleTask(id = 3, date = date.plusDays(2), category = "Genel", completed = false)
        val resolved = resolveFocusSessionTask(listOf(otherDay), date)
        assertEquals(otherDay, resolved)
    }

    @Test
    fun `resolve free focus when no tasks`() {
        val resolved = resolveFocusSessionTask(emptyList(), date)
        assertTrue(isFreeFocusTask(resolved))
        assertEquals(date, resolved.dayDate)
    }

    @Test
    fun `pomodoro route alias recognized`() {
        assertTrue(isPomodoroRoute(ZenRoutes.FOCUS))
        assertTrue(isPomodoroRoute(ZenRoutes.POMODORO))
        assertFalse(isPomodoroRoute(ZenRoutes.PLAN))
    }

    private fun sampleTask(
        id: Int,
        date: LocalDate,
        category: String,
        completed: Boolean,
    ) = Task(
        id = id,
        scheduleDayIndex = scheduleDayIndexForDateOrNegative(date),
        dayDate = date,
        category = category,
        text = "Görev $id",
        completed = completed,
    )
}
