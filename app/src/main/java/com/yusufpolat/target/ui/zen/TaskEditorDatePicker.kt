package com.yusufpolat.target.ui.zen

import androidx.fragment.app.FragmentActivity
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.MaterialDatePicker
import com.yusufpolat.target.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val taskEditorDateDisplayFormatter =
    DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.forLanguageTag("tr-TR"))

/** Kart üzerinde gösterim: seçili tarih veya "Tarih seç". */
fun taskEditorDateDisplay(date: LocalDate?): String =
    date?.format(taskEditorDateDisplayFormatter) ?: "Tarih seç"

private fun localDateToPickerMillis(date: LocalDate): Long =
    date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

/** MaterialDatePicker seçimini ViewModel [java.time.LocalDate]'e çevirir. */
fun pickerMillisToLocalDate(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()

/**
 * [MaterialDatePicker] — başlangıç sınırı bugün; varsayılan açılış bugün veya seçili tarih.
 * Legacy DatePickerDialog kullanılmaz.
 */
fun showMaterialDatePicker(
    activity: FragmentActivity,
    currentDate: LocalDate?,
    onDateSelected: (LocalDate) -> Unit,
) {
    val today = LocalDate.now()
    val startMillis = localDateToPickerMillis(today)
    val constraints = CalendarConstraints.Builder()
        .setStart(startMillis)
        .build()

    val openTo = when {
        currentDate == null -> today
        currentDate.isBefore(today) -> today
        else -> currentDate
    }

    val picker = MaterialDatePicker.Builder.datePicker()
        .setTheme(R.style.ThemeOverlay_Target_MaterialCalendar_Light)
        .setTitleText("Tarih seçin")
        .setSelection(localDateToPickerMillis(openTo))
        .setCalendarConstraints(constraints)
        .build()

    picker.addOnPositiveButtonClickListener { selection ->
        onDateSelected(pickerMillisToLocalDate(selection))
    }
    picker.show(activity.supportFragmentManager, "task_editor_date_picker")
}
