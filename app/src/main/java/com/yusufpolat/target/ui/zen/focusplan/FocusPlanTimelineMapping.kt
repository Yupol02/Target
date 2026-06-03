package com.yusufpolat.target.ui.zen.focusplan

import com.yusufpolat.target.data.TimelineDay
import java.time.LocalDate

fun List<TimelineDay>.toDatePillUiModels(selectedDate: LocalDate): List<DatePillUiModel> =
    map { day ->
        DatePillUiModel(
            key = day.date.toEpochDay(),
            dayName = day.shortLabel,
            dayNumber = day.date.dayOfMonth.toString(),
            isSelected = day.date == selectedDate,
        )
    }

fun datePillKeyToLocalDate(key: Long): LocalDate = LocalDate.ofEpochDay(key)
