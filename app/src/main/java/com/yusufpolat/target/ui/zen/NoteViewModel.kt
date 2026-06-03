package com.yusufpolat.target.ui.zen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yusufpolat.target.data.JournalEntry
import com.yusufpolat.target.data.repository.JournalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Not ekle / düzenle form durumu. Yapılandırma değişimlerinde hayatta kalır;
 * birincil state tutucu onSaveInstanceState değil, [formState] StateFlow'dur.
 */
@HiltViewModel
class NoteViewModel @Inject constructor(
    private val journalRepository: JournalRepository,
) : ViewModel() {

    private val _formState = MutableStateFlow<NoteFormState?>(null)
    val formState: StateFlow<NoteFormState?> = _formState.asStateFlow()

    fun open(existingEntry: JournalEntry?, date: LocalDate = LocalDate.now()) {
        _formState.value = when {
            existingEntry != null -> NoteFormState.fromExisting(existingEntry)
            else -> NoteFormState.fresh(date)
        }
    }

    fun updateForm(transform: NoteFormState.() -> NoteFormState) {
        _formState.update { cur -> cur?.transform() }
    }

    fun dismissForm() {
        _formState.value = null
    }

    /**
     * Geri / sheet kapatma: form temizse kapatır; kirliyse `false` döner — UI onay diyaloğu göstermeli.
     * Compose karşılığı: [androidx.activity.compose.BackHandler] (OnBackPressedCallback).
     */
    /** @param form Sheet'teki yerel metin ile birleştirilmiş anlık form. */
    fun requestDismiss(form: NoteFormState? = null): Boolean {
        val snapshot = form ?: _formState.value ?: return true
        return if (snapshot.isDirty) {
            false
        } else {
            dismissForm()
            true
        }
    }

    /** Onay diyaloğunda "Vazgeç" — kaydedilmemiş veriyi at ve kapat. */
    fun confirmDiscard() {
        dismissForm()
    }

    /** Onay diyaloğunda "Kaydet" — kaydet ve kapat. */
    fun saveAndDismiss() {
        val form = _formState.value ?: return
        viewModelScope.launch {
            journalRepository.upsert(
                JournalEntry(
                    date = form.date,
                    mood = form.mood,
                    energy = form.energy.coerceIn(1, 5),
                    text = form.body.trim(),
                ),
            )
            dismissForm()
        }
    }
}
