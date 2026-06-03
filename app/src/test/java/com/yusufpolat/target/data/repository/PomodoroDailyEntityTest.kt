package com.yusufpolat.target.data.repository

import com.yusufpolat.target.data.db.PomodoroDailyEntity
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PomodoroDailyEntityTest {

    @Test
    fun `displayMinutes prefers durationSeconds over legacy minutes column`() {
        val entity = PomodoroDailyEntity(
            date = LocalDate.of(2026, 5, 31),
            count = 1,
            minutes = 15,
            durationSeconds = 90,
        )
        assertEquals(1, entity.displayMinutes())
    }

    @Test
    fun `displayMinutes falls back to minutes when durationSeconds is zero`() {
        val entity = PomodoroDailyEntity(
            date = LocalDate.of(2026, 5, 31),
            count = 1,
            minutes = 3,
            durationSeconds = 0,
        )
        assertEquals(3, entity.displayMinutes())
    }
}
