package com.yusufpolat.target.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SentimentDissatisfied
import androidx.compose.material.icons.outlined.SentimentNeutral
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.SentimentVeryDissatisfied
import androidx.compose.material.icons.outlined.SentimentVerySatisfied
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Günlük ruh hâli — 5 kademeli spektrum (3 ikonlu yapıdan daha zengin geri bildirim).
 */
enum class JournalMood(
    val label: String,
    val shortLabel: String,
    val icon: ImageVector,
    val accent: Color,
    val chipBg: Color,
) {
    ROUGH(
        label = "Zor",
        shortLabel = "Zor",
        icon = Icons.Outlined.SentimentVeryDissatisfied,
        accent = Color(0xFFDC2626),
        chipBg = Color(0xFFFEE2E2),
    ),
    LOW(
        label = "Düşük",
        shortLabel = "Düşük",
        icon = Icons.Outlined.SentimentDissatisfied,
        accent = Color(0xFFF97316),
        chipBg = Color(0xFFFFEDD5),
    ),
    NEUTRAL(
        label = "Dengeli",
        shortLabel = "Dengeli",
        icon = Icons.Outlined.SentimentNeutral,
        accent = Color(0xFFF59E0B),
        chipBg = Color(0xFFFEF3C7),
    ),
    GOOD(
        label = "İyi",
        shortLabel = "İyi",
        icon = Icons.Outlined.SentimentSatisfied,
        accent = Color(0xFF22C55E),
        chipBg = Color(0xFFD1FAE5),
    ),
    GREAT(
        label = "Harika",
        shortLabel = "Harika",
        icon = Icons.Outlined.SentimentVerySatisfied,
        accent = Color(0xFF059669),
        chipBg = Color(0xFFCCFBF1),
    ),
}

data class JournalEntry(
    val date: LocalDate,
    val mood: JournalMood,
    /** 1–5: düşükten yüksek enerji */
    val energy: Int,
    val text: String,
)

private val trDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("tr"))

fun formatJournalDayLabel(date: LocalDate): String {
    val today = LocalDate.now()
    return when {
        date == today -> "Bugün"
        date == today.minusDays(1) -> "Dün"
        else -> date.format(trDateFormatter)
    }
}

/** Timeline kartları için tarih (örn. 25.05.2026). */
fun formatJournalTimelineCardDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.forLanguageTag("tr")))

/** Geçmiş yansıma kartları için kısa tarih (örn. "Pzt · 11 Nis"). */
fun formatJournalPastCardDateLabel(date: LocalDate): String {
    val wd = when (date.dayOfWeek) {
        DayOfWeek.MONDAY -> "Pzt"
        DayOfWeek.TUESDAY -> "Sal"
        DayOfWeek.WEDNESDAY -> "Çar"
        DayOfWeek.THURSDAY -> "Per"
        DayOfWeek.FRIDAY -> "Cum"
        DayOfWeek.SATURDAY -> "Cmt"
        DayOfWeek.SUNDAY -> "Paz"
    }
    val dm = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("tr"))
    return "$wd · ${date.format(dm)}"
}

fun moodSummaryLine(mood: JournalMood, energy: Int): String {
    val energyWord = when (energy) {
        1, 2 -> "düşük enerji"
        3 -> "orta enerji"
        else -> "yüksek enerji"
    }
    return "${mood.label} · $energyWord"
}

/** Takvim haftası: Pazartesi–Pazar (yerel). */
fun calendarWeekBounds(reference: LocalDate): Pair<LocalDate, LocalDate> {
    val monday = reference.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val sunday = monday.plusDays(6)
    return monday to sunday
}

fun formatWeekRangeLabel(start: LocalDate, end: LocalDate): String {
    val monthYear = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("tr"))
    return when {
        start.monthValue == end.monthValue && start.year == end.year ->
            "${start.dayOfMonth}–${end.dayOfMonth} ${start.format(monthYear)}"
        else -> {
            val dm = DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("tr"))
            "${start.format(dm)} – ${end.format(dm)} ${end.year}"
        }
    }
}

/** Haftalık dağılımda kayıtların hangi günlerde olduğunu göstermek için (örn. "Pzt · Per · Cmt"). */
fun shortWeekdayHintsTr(dates: List<LocalDate>): String {
    if (dates.isEmpty()) return ""
    return dates.distinct().sorted().joinToString(" · ") { d ->
        when (d.dayOfWeek) {
            DayOfWeek.MONDAY -> "Pzt"
            DayOfWeek.TUESDAY -> "Sal"
            DayOfWeek.WEDNESDAY -> "Çar"
            DayOfWeek.THURSDAY -> "Per"
            DayOfWeek.FRIDAY -> "Cum"
            DayOfWeek.SATURDAY -> "Cmt"
            DayOfWeek.SUNDAY -> "Paz"
        }
    }
}

data class WeeklyMoodSummary(
    val weekStart: LocalDate,
    val weekEnd: LocalDate,
    /** Bu hafta içindeki kayıt sayısı */
    val entriesInWeek: Int,
    /** 0..4; kayıt yoksa null */
    val averageMoodOrdinal: Float?,
    /** 1..5; kayıt yoksa null */
    val averageEnergy: Float?,
    val moodCounts: Map<JournalMood, Int>,
)

fun computeWeeklyMoodSummary(
    entries: List<JournalEntry>,
    referenceDate: LocalDate = LocalDate.now(),
): WeeklyMoodSummary {
    val (weekStart, weekEnd) = calendarWeekBounds(referenceDate)
    val inWeek = entries.filter { d ->
        !d.date.isBefore(weekStart) && !d.date.isAfter(weekEnd)
    }
    val avgMood = if (inWeek.isEmpty()) {
        null
    } else {
        inWeek.map { it.mood.ordinal.toDouble() }.average().toFloat()
    }
    val avgEnergy = if (inWeek.isEmpty()) {
        null
    } else {
        inWeek.map { it.energy.toDouble() }.average().toFloat()
    }
    val counts = JournalMood.entries.associateWith { m -> inWeek.count { it.mood == m } }
    return WeeklyMoodSummary(weekStart, weekEnd, inWeek.size, avgMood, avgEnergy, counts)
}

/** Ortalama ordinal (0..4) için en yakın ruh hâli etiketi */
fun journalMoodFromAverageOrdinal(avgOrdinal: Float): JournalMood {
    val idx = avgOrdinal.roundToInt().coerceIn(0, JournalMood.entries.lastIndex)
    return JournalMood.entries[idx]
}
