package com.yusufpolat.target.ui.zen

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class TaskEditorDatePickerTest {

    @Test
    fun `taskEditorDateDisplay shows placeholder when null`() {
        assertEquals("Tarih seç", taskEditorDateDisplay(null))
    }

    @Test
    fun `taskEditorDateDisplay formats Turkish locale`() {
        val formatted = taskEditorDateDisplay(LocalDate.of(2026, 5, 31))
        assertEquals("31 May 2026", formatted)
    }

    @Test
    fun `pickerMillisToLocalDate round trips through system zone`() {
        val date = LocalDate.of(2026, 5, 31)
        val millis = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals(date, pickerMillisToLocalDate(millis))
    }
}
