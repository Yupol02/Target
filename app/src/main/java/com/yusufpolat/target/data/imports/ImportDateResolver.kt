package com.yusufpolat.target.data.imports

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.util.Locale

/**
 * E-tablo / CSV / PDF metninden gelen tarih ifadelerini [referenceDate] (varsayılan bugün)
 * ile hizalayarak [LocalDate]'e çevirir.
 */
object ImportDateResolver {

    private val isoFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    private val numericFormatters: List<DateTimeFormatter> = listOf(
        DateTimeFormatter.ofPattern("dd.MM.yyyy"),
        DateTimeFormatter.ofPattern("d.M.yyyy"),
        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
        DateTimeFormatter.ofPattern("d/M/yyyy"),
        DateTimeFormatter.ofPattern("dd-MM-yyyy"),
        DateTimeFormatter.ofPattern("d-M-yyyy"),
        DateTimeFormatter.ofPattern("yyyy/MM/dd"),
        DateTimeFormatter.ofPattern("yyyy.MM.dd"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd"),
        DateTimeFormatter.ofPattern("dd.MM.yy"),
        DateTimeFormatter.ofPattern("d.M.yy"),
        DateTimeFormatter.ofPattern("dd/MM/yy"),
        DateTimeFormatter.ofPattern("d/M/yy"),
    )

    private val partialDayMonthFormatters: List<DateTimeFormatter> = listOf(
        DateTimeFormatter.ofPattern("d.M"),
        DateTimeFormatter.ofPattern("dd.MM"),
        DateTimeFormatter.ofPattern("d/M"),
        DateTimeFormatter.ofPattern("dd/MM"),
    )

    private val trMonths: Map<String, Int> = mapOf(
        "ocak" to 1, "şubat" to 2, "subat" to 2, "mart" to 3, "nisan" to 4,
        "mayıs" to 5, "mayis" to 5, "haziran" to 6, "temmuz" to 7,
        "ağustos" to 8, "agustos" to 8, "eylül" to 9, "eylul" to 9,
        "ekim" to 10, "kasım" to 11, "kasim" to 11, "aralık" to 12, "aralik" to 12,
    )

    private val trMonthRegex = Regex("""(\d{1,2})\s+([A-Za-zçğıöşüÇĞİÖŞÜ]+)\s+(\d{4})""")
    private val spaceSeparatedDateRegex = Regex("""^(\d{1,2})\s+(\d{1,2})\s+(\d{4})$""")
    private val dayOnlyRegex = Regex("""^(\d{1,2})$""")
    private val dayOffsetRegex = Regex("""(?i)^g[uü]n\s*(\d+)$""")
    private val excelSerialRegex = Regex("""^\d{4,6}(\.\d+)?$""")

    private val relativeTokens: Map<String, (LocalDate) -> LocalDate> = mapOf(
        "bugun" to { it },
        "bugün" to { it },
        "today" to { it },
        "yarin" to { d -> d.plusDays(1) },
        "yarın" to { d -> d.plusDays(1) },
        "tomorrow" to { d -> d.plusDays(1) },
        "dun" to { d -> d.minusDays(1) },
        "dün" to { d -> d.minusDays(1) },
        "yesterday" to { d -> d.minusDays(1) },
    )

    private val weekdayTokens: Map<String, DayOfWeek> = mapOf(
        "pazartesi" to DayOfWeek.MONDAY, "monday" to DayOfWeek.MONDAY, "mon" to DayOfWeek.MONDAY,
        "sali" to DayOfWeek.TUESDAY, "salı" to DayOfWeek.TUESDAY, "tuesday" to DayOfWeek.TUESDAY, "tue" to DayOfWeek.TUESDAY,
        "carsamba" to DayOfWeek.WEDNESDAY, "çarşamba" to DayOfWeek.WEDNESDAY, "wednesday" to DayOfWeek.WEDNESDAY, "wed" to DayOfWeek.WEDNESDAY,
        "persembe" to DayOfWeek.THURSDAY, "perşembe" to DayOfWeek.THURSDAY, "thursday" to DayOfWeek.THURSDAY, "thu" to DayOfWeek.THURSDAY,
        "cuma" to DayOfWeek.FRIDAY, "friday" to DayOfWeek.FRIDAY, "fri" to DayOfWeek.FRIDAY,
        "cumartesi" to DayOfWeek.SATURDAY, "saturday" to DayOfWeek.SATURDAY, "sat" to DayOfWeek.SATURDAY,
        "pazar" to DayOfWeek.SUNDAY, "sunday" to DayOfWeek.SUNDAY, "sun" to DayOfWeek.SUNDAY,
    )

    fun parse(raw: String?, referenceDate: LocalDate = LocalDate.now()): LocalDate? {
        if (raw.isNullOrBlank()) return null
        val normalized = normalizeToken(raw)
        if (normalized.isEmpty()) return null

        relativeTokens[normalized]?.let { return it(referenceDate) }

        weekdayTokens[normalized]?.let { return nearestWeekdayOnOrAfter(referenceDate, it) }

        dayOffsetRegex.find(normalized)?.let { m ->
            val dayNum = m.groupValues[1].toIntOrNull() ?: return@let null
            if (dayNum >= 1) return referenceDate.plusDays((dayNum - 1).toLong())
        }

        val trimmed = raw.trim().removePrefix("\uFEFF").removeSuffix("Z")
        val isoDatePart = trimmed.substringBefore('T')
        if (isoDatePart.length >= 8 && isoDatePart[4] == '-') {
            runCatching { return LocalDate.parse(isoDatePart, isoFormatter) }
        }

        val datePart = trimmed

        if (excelSerialRegex.matches(datePart.replace(',', '.'))) {
            parseExcelSerial(datePart.replace(',', '.').toDouble())?.let { return it }
        }

        for (f in numericFormatters) {
            runCatching { return LocalDate.parse(datePart, f) }
        }

        spaceSeparatedDateRegex.find(datePart)?.let { m ->
            val (d, mo, y) = m.destructured
            return runCatching {
                LocalDate.of(y.toInt(), mo.toInt(), d.toInt())
            }.getOrNull()
        }

        trMonthRegex.find(datePart)?.let { m ->
            val (d, mName, y) = m.destructured
            val monthIdx = trMonths[mName.lowercase(Locale.forLanguageTag("tr"))]
            if (monthIdx != null) {
                return runCatching { LocalDate.of(y.toInt(), monthIdx, d.toInt()) }.getOrNull()
            }
        }

        for (f in partialDayMonthFormatters) {
            runCatching {
                val parsed = f.parse(datePart)
                val day = parsed.get(ChronoField.DAY_OF_MONTH)
                val month = parsed.get(ChronoField.MONTH_OF_YEAR)
                return LocalDate.of(referenceDate.year, month, day)
            }
        }

        dayOnlyRegex.find(datePart)?.let { m ->
            val day = m.groupValues[1].toInt()
            if (day in 1..31) {
                return runCatching {
                    LocalDate.of(referenceDate.year, referenceDate.month, day)
                }.getOrElse {
                    referenceDate.withDayOfMonth(1).plusMonths(1).withDayOfMonth(day.coerceAtMost(28))
                }
            }
        }

        return null
    }

    /** Hücre / satır metnindeki fazla boşluk ve NBSP temizliği. */
    fun normalizeCell(raw: String?): String =
        raw?.replace('\u00A0', ' ')
            ?.trim()
            ?.replace(Regex("""\s+"""), " ")
            .orEmpty()

    private fun normalizeToken(raw: String): String {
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

    private fun nearestWeekdayOnOrAfter(from: LocalDate, target: DayOfWeek): LocalDate {
        var cursor = from
        repeat(7) {
            if (cursor.dayOfWeek == target) return cursor
            cursor = cursor.plusDays(1)
        }
        return from
    }

    /** Excel / Sheets seri gün numarası (1900 tarih sistemi). */
    private fun parseExcelSerial(serial: Double): LocalDate? {
        if (serial < 1.0 || serial > 1_000_000.0) return null
        val days = serial.toLong()
        return runCatching {
            LocalDate.of(1899, 12, 30).plusDays(days)
        }.getOrNull()
    }
}
