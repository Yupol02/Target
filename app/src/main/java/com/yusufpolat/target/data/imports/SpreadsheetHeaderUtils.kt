package com.yusufpolat.target.data.imports

import java.util.Locale

internal fun normalizeHeaderLabel(raw: String): String {
    val lowered = raw.trim().lowercase(Locale.forLanguageTag("tr"))
    val sb = StringBuilder()
    for (c in lowered) {
        sb.append(
            when (c) {
                'ç' -> 'c'; 'ğ' -> 'g'; 'ı' -> 'i'; 'ö' -> 'o'; 'ş' -> 's'; 'ü' -> 'u'
                else -> c
            },
        )
    }
    return sb.toString().replace(Regex("""[^a-z0-9]"""), "")
}

internal fun isTarihColumn(header: String): Boolean {
    val n = normalizeHeaderLabel(header)
    return n.contains("tarih") || n == "date" || n == "datetime"
}

/** Program günü sütunu (1, 2, 3…) — görev kategorisi değil. */
internal fun isGunColumn(header: String): Boolean {
    val n = normalizeHeaderLabel(header)
    if (n.contains("tarih")) return false
    return n == "gun" || n == "day" || n == "gunno" || n == "dayno" ||
        n == "haftaningunu" || (n.startsWith("gun") && n.length <= 5) ||
        n == "pazar" || n == "pazartesi" || n == "sali" || n == "carsamba" ||
        n == "persembe" || n == "cuma" || n == "cumartesi"
}

private val trailingTimeRange = Regex(
    """\s*\(\s*\d{1,2}\s*:\s*\d{2}\s*[-–]\s*\d{1,2}\s*:\s*\d{2}\s*\)\s*$""",
)

/** Kullanıcının başlık metnini korur; yalnızca sondaki saat aralığını (varsa) kaldırır. */
internal fun cleanCategoryHeader(header: String): String = displayCategoryHeader(header)

internal fun displayCategoryHeader(header: String): String {
    val trimmed = header.trim()
    if (trimmed.isEmpty()) return ""
    val withoutTime = trailingTimeRange.replace(trimmed, "").trim()
    return withoutTime.ifBlank { trimmed }
}

internal fun isLikelyWeekdayLabel(value: String): Boolean {
    val n = normalizeHeaderLabel(value)
    return n in setOf(
        "pazar", "pazartesi", "sali", "salı", "carsamba", "çarşamba",
        "persembe", "perşembe", "cuma", "cumartesi",
        "sunday", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday",
    )
}
