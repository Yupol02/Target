package com.yusufpolat.target.ui.zen

import org.junit.Assert.assertEquals
import org.junit.Test

class TaskEditorTimePickerTest {

    @Test
    fun `formatTaskEditorTime zero pads hour and minute`() {
        assertEquals("06:05", formatTaskEditorTime(6, 5))
        assertEquals("00:00", formatTaskEditorTime(0, 0))
    }

    @Test
    fun `taskEditorTimeDisplay shows placeholder when empty`() {
        assertEquals("--:--", taskEditorTimeDisplay(null))
        assertEquals("--:--", taskEditorTimeDisplay(""))
        assertEquals("14:30", taskEditorTimeDisplay("14:30"))
    }

    @Test
    fun `parseTaskEditorTimeForPicker reads first segment of range`() {
        assertEquals(6 to 0, parseTaskEditorTimeForPicker("06:00-08:00"))
        assertEquals(14 to 30, parseTaskEditorTimeForPicker("14:30"))
    }
}
