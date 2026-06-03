package com.yusufpolat.target.ui.zen

import android.text.format.DateFormat
import androidx.fragment.app.FragmentActivity
import com.google.android.material.timepicker.MaterialTimePicker
import com.yusufpolat.target.R
import com.google.android.material.timepicker.TimeFormat
import java.util.Locale

/** Görev editörü saat alanı — HH:mm biçiminde gösterim. */
fun formatTaskEditorTime(hour: Int, minute: Int): String =
    String.format(Locale.US, "%02d:%02d", hour, minute)

/** Mevcut saat dizesinden (örn. "06:00" veya "06:00-08:00") başlangıç saati çıkarır. */
fun parseTaskEditorTimeForPicker(time: String?): Pair<Int, Int> {
    val segment = time?.substringBefore('-')?.trim().orEmpty()
    val parts = segment.split(':')
    if (parts.size >= 2) {
        val hour = parts[0].toIntOrNull()
        val minute = parts[1].toIntOrNull()
        if (hour != null && minute != null && hour in 0..23 && minute in 0..59) {
            return hour to minute
        }
    }
    return 0 to 0
}

fun taskEditorTimeDisplay(time: String?): String =
    time?.takeIf { it.isNotBlank() } ?: "--:--"

/**
 * [com.google.android.material.timepicker.MaterialTimePicker] — cihaz locale'ine göre
 * 12/24 saat formatı; seçim [formatTaskEditorTime] ile ViewModel'e yazılır.
 */
fun showMaterialTimePicker(
    activity: FragmentActivity,
    initialHour: Int,
    initialMinute: Int,
    onTimeSelected: (hour: Int, minute: Int) -> Unit,
) {
    val use24h = DateFormat.is24HourFormat(activity)
    val picker = MaterialTimePicker.Builder()
        .setTheme(R.style.ThemeOverlay_Target_MaterialTimePicker_Light)
        .setTimeFormat(if (use24h) TimeFormat.CLOCK_24H else TimeFormat.CLOCK_12H)
        .setHour(initialHour.coerceIn(0, 23))
        .setMinute(initialMinute.coerceIn(0, 59))
        .build()
    picker.addOnPositiveButtonClickListener {
        onTimeSelected(picker.hour, picker.minute)
    }
    picker.show(activity.supportFragmentManager, "task_editor_time_picker")
}
