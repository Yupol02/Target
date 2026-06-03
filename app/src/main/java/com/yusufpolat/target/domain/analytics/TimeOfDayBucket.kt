package com.yusufpolat.target.domain.analytics

import com.yusufpolat.target.data.Task

/**
 * Günü altı periyoda böler. Apple Health'in "Sleep / Active / Mindful" zaman blokları
 * gibi insan zihninin doğal olarak gruplandırdığı dilimler — saat bazlı 24'lü ızgaradan
 * kaçınıyoruz çünkü %5 dolulukla bilgi yoğunluğu düşer.
 *
 * [hourRange] etiket aralığı (ör. "10–13" → 10, 11, 12, 13 dahil).
 * Gece dilimi 21:00–05:00 arası modüler mantıkla [contains] içinde ele alınır.
 */
enum class TimeOfDayBucket(
    val label: String,
    val shortLabel: String,
    private val startHour: Int,
    private val endHour: Int,
) {
    EARLY_MORNING("Erken Sabah", "05–06", 5, 6),
    MORNING_FOCUS("Sabah Odak", "07–09", 7, 9),
    MIDDAY("Öğle", "10–13", 10, 13),
    AFTERNOON("Öğleden Sonra", "14–16", 14, 16),
    EVENING("Akşam", "17–20", 17, 20),
    NIGHT("Gece", "21–04", 21, 4);

    fun contains(hour24: Int): Boolean {
        if (hour24 !in 0..23) return false
        return if (startHour < endHour) {
            hour24 in startHour..endHour
        } else {
            hour24 >= startHour || hour24 <= endHour
        }
    }

    companion object {
        /** İlk eşleşen dilim; enum sırası örtüşmelerde önceliği belirler. */
        fun fromHour(hour24: Int): TimeOfDayBucket =
            entries.firstOrNull { it.contains(hour24) } ?: NIGHT
    }
}

/**
 * Görevin zaman dilimini deterministik olarak çözer:
 * 1) `time` alanında aralık varsa (ör. "09:15–12:15") orta saat kullanılır.
 * 2) Tek başlangıç saati "HH:mm" ile okunur.
 * 3) Yoksa kategoriye göre varsayılan dilime düşer.
 */
fun Task.resolveTimeBucket(): TimeOfDayBucket {
    val range = parseHourRangeFromLabel(time)
    if (range != null) {
        val mid = (range.first + range.last) / 2
        return TimeOfDayBucket.fromHour(mid.coerceIn(0, 23))
    }
    val parsed = parseStartHourFromLabel(time)
    if (parsed != null) return TimeOfDayBucket.fromHour(parsed)
    return categoryDefaultTimeBucket(category)
}

/**
 * "06:00–08:00", "09:15-12:15", "10:00 – 13:00" gibi aralıklardan saat uçlarını okur.
 */
internal fun parseHourRangeFromLabel(raw: String?): IntRange? {
    if (raw.isNullOrBlank()) return null
    val match = Regex(
        """^\s*(\d{1,2})\s*[:.]\s*\d{1,2}\s*[-–—~]\s*(\d{1,2})\s*[:.]\s*\d{1,2}""",
    ).find(raw) ?: return null
    val start = match.groupValues[1].toIntOrNull() ?: return null
    val end = match.groupValues[2].toIntOrNull() ?: return null
    if (start !in 0..23 || end !in 0..23) return null
    return if (start <= end) start..end else start..23 // gece taşması: başlangıç saatine odaklan
}

internal fun parseStartHourFromLabel(raw: String?): Int? {
    if (raw.isNullOrBlank()) return null
    val match = Regex("""^\s*(\d{1,2})\s*[:.]\s*(\d{1,2})""").find(raw) ?: return null
    val hour = match.groupValues[1].toIntOrNull() ?: return null
    return if (hour in 0..23) hour else null
}

private fun categoryDefaultTimeBucket(category: String): TimeOfDayBucket = when (category) {
    "Sabah Rutini" -> TimeOfDayBucket.EARLY_MORNING
    "Sabah Odak" -> TimeOfDayBucket.MORNING_FOCUS
    "Öğle Uygulama" -> TimeOfDayBucket.MIDDAY
    "Fiziksel Disiplin" -> TimeOfDayBucket.AFTERNOON
    "Akşam Üstü" -> TimeOfDayBucket.AFTERNOON
    "Mental Temizlik" -> TimeOfDayBucket.EVENING
    "Kültürel Kapanış" -> TimeOfDayBucket.NIGHT
    else -> TimeOfDayBucket.MIDDAY
}
