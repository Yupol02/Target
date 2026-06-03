package com.yusufpolat.target.ui.zen

import com.yusufpolat.target.data.JournalMood
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NoteFormStateTest {

    @Test
    fun `fresh form is not dirty`() {
        val form = NoteFormState.fresh(LocalDate.of(2026, 5, 31))
        assertTrue(form.isAtDefaults)
        assertFalse(form.isDirty)
    }

    @Test
    fun `body change marks form dirty`() {
        val form = NoteFormState.fresh(LocalDate.of(2026, 5, 31))
            .copy(body = "Merhaba")
        assertTrue(form.isDirty)
    }

    @Test
    fun `mood change marks form dirty`() {
        val form = NoteFormState.fresh(LocalDate.of(2026, 5, 31))
            .copy(mood = JournalMood.GOOD)
        assertTrue(form.isDirty)
    }

    @Test
    fun `existing entry unchanged is not dirty`() {
        val form = NoteFormState(
            date = LocalDate.of(2026, 5, 31),
            body = "Kayıtlı not",
            mood = JournalMood.GOOD,
            energy = 4,
            isEditing = true,
        )
        assertFalse(form.isDirty)
    }
}
