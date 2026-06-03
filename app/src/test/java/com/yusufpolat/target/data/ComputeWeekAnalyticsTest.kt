package com.yusufpolat.target.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ComputeWeekAnalyticsTest {

    @Test
    fun computeWeekAnalytics_usesSelectedDate_notTimelineIndex() {
        val date = LocalDate.of(2026, 6, 15)
        val tasks = listOf(
            Task(
                id = 1,
                entityId = 1L,
                scheduleDayIndex = -1,
                dayDate = date,
                category = "Genel",
                text = "Görev A",
                completed = true,
            ),
            Task(
                id = 2,
                entityId = 2L,
                scheduleDayIndex = -1,
                dayDate = date,
                category = "Genel",
                text = "Görev B",
                completed = false,
            ),
        )
        val analytics = computeWeekAnalytics(tasks, selectedDate = date)
        assertEquals(50, analytics.selectedDayPercent)
    }

    @Test
    fun computeWeekAnalytics_emptyTasks_returnsSafeDefaults() {
        val date = LocalDate.of(2026, 6, 15)
        val analytics = computeWeekAnalytics(emptyList(), selectedDate = date)
        assertEquals(0, analytics.weekAveragePercent)
        assertEquals(0, analytics.selectedDayPercent)
        assertEquals(0, analytics.completedInWeek)
        assertEquals(0, analytics.totalInWeek)
        assertEquals(7, analytics.weeklyBars.size)
        assertEquals(false, analytics.canGoToPreviousWeek)
        assertEquals(false, analytics.canGoToNextWeek)
        assertEquals(null, analytics.priorWeekAveragePercent)
        assertEquals(null, analytics.weekOverWeekDelta)
    }
}
