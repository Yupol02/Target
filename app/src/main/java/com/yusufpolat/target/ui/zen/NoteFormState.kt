package com.yusufpolat.target.ui.zen

import com.yusufpolat.target.data.JournalEntry
import com.yusufpolat.target.data.JournalMood
import java.time.LocalDate

const val NOTE_BODY_MAX_CHARS = 2000

/**
 * Günlük not / check-in formu. Alanlar [NoteViewModel.updateForm] ile her değişimde
 * StateFlow'a yazılır; baseline alanları yalnızca açılış anında yakalanır.
 */
data class NoteFormState(
    val date: LocalDate,
    val title: String = "",
    val body: String = "",
    val mood: JournalMood = JournalMood.NEUTRAL,
    val energy: Int = 3,
    val isEditing: Boolean = false,
    private val baselineTitle: String = title,
    private val baselineBody: String = body,
    private val baselineMood: JournalMood = mood,
    private val baselineEnergy: Int = energy,
) {
    /** Duygu rengi — [JournalMood.ordinal] (renk kodlu chip'ler için). */
    val color: Int get() = mood.ordinal

    val isDirty: Boolean
        get() = title != baselineTitle ||
            body != baselineBody ||
            mood != baselineMood ||
            energy != baselineEnergy

    /** Tüm alanlar varsayılan / kaydedilmiş baseline ile aynı mı. */
    val isAtDefaults: Boolean get() = !isDirty

    companion object {
        fun fromExisting(entry: JournalEntry): NoteFormState = NoteFormState(
            date = entry.date,
            title = "",
            body = entry.text,
            mood = entry.mood,
            energy = entry.energy,
            isEditing = true,
        )

        fun fresh(date: LocalDate): NoteFormState = NoteFormState(
            date = date,
            title = "",
            body = "",
            mood = JournalMood.NEUTRAL,
            energy = 3,
            isEditing = false,
        )
    }
}
