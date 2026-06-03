package com.yusufpolat.target.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ScheduleDataDateTest {

    @Test
    fun scheduleDayToLocalDate_validIndex_returnsProgramDate() {
        assertEquals(scheduleStart, scheduleDayToLocalDate(0))
        assertEquals(scheduleStart.plusDays(1), scheduleDayToLocalDate(1))
    }

    @Test
    fun scheduleDayToLocalDate_outOfRange_doesNotThrow() {
        scheduleDayToLocalDate(999)
        scheduleDayToLocalDate(-3)
    }

    @Test
    fun scheduleDayToLocalDate_negative_returnsProgramStart() {
        assertEquals(scheduleStart, scheduleDayToLocalDate(-1))
    }
}
