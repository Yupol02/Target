package com.yusufpolat.target.data.imports

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * CSV / Excel / PDF hücrelerindeki tarih değerlerini [LocalDate]'e çevirir.
 */
internal object ImportDateCellParser {

    private val strictDateFormatters = listOf(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("dd.MM.yyyy"),
        DateTimeFormatter.ofPattern("d.M.yyyy"),
        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
        DateTimeFormatter.ofPattern("d/M/yyyy"),
        DateTimeFormatter.ofPattern("dd-MM-yyyy"),
        DateTimeFormatter.ofPattern("d-M-yyyy"),
        DateTimeFormatter.ofPattern("yyyy.MM.dd"),
    )

    private val trMonthRegex = Regex("""^(\d{1,2})\s+([A-Za-zçğıöşüÇĞİÖŞÜ]{3,})\s+(\d{4})$""")

    private val leadingDatePatterns = listOf(
        Regex("""^(\d{4}-\d{2}-\d{2})\s+(.+)$"""),
        Regex("""^(\d{1,2}\.\d{1,2}\.\d{4})\s+(.+)$"""),
        Regex("""^(\d{1,2}/\d{1,2}/\d{4})\s+(.+)$"""),
        Regex("""^(\d{1,2}\s+[A-Za-zçğıöşüÇĞİÖŞÜ]{3,}\s+\d{4})\s+(.+)$"""),
    )

    private val labeledDateRegex = Regex("""(?i)^(tarih|date)\s*:\s*(.+)$""")

    private val trMonths = mapOf(
        "ocak" to 1, "subat" to 2, "mart" to 3, "nisan" to 4, "mayis" to 5, "mayi" to 5,
        "haziran" to 6, "temmuz" to 7, "agustos" to 8, "eylul" to 9, "ekim" to 10,
        "kasim" to 11, "aralik" to 12,
    )

    private val excelSerialRegex = Regex("""^\d{4,6}(\.\d+)?$""")

    fun parse(raw: String?): LocalDate? {
        val trimmed = ImportDateResolver.normalizeCell(raw)
        if (trimmed.isEmpty()) return null

        val datePart = when {
            trimmed.length > 10 && trimmed.contains('T') -> trimmed.substringBefore('T').trim()
            else -> trimmed
        }

        return parseCore(datePart)
    }

    /** Satır başındaki tarih + kalan metin (PDF tek satır planları). */
    fun parseLeadingDateLine(line: String): Pair<LocalDate, String>? {
        val trimmed = line.trim()
        parse(trimmed)?.let { return it to "" }

        labeledDateRegex.find(trimmed)?.let { match ->
            val rest = match.groupValues[2].trim()
            parse(rest)?.let { return it to "" }
            val firstToken = rest.substringBefore(' ').trim()
            parse(firstToken)?.let { date ->
                val task = rest.removePrefix(firstToken).trim()
                return date to task
            }
        }

        for (pattern in leadingDatePatterns) {
            val match = pattern.find(trimmed) ?: continue
            val dateToken = match.groupValues[1]
            val rest = match.groupValues[2].trim()
            parse(dateToken)?.let { return it to rest }
        }

        return null
    }

    private fun parseCore(datePart: String): LocalDate? {
        for (formatter in strictDateFormatters) {
            try {
                return LocalDate.parse(datePart, formatter)
            } catch (_: DateTimeParseException) {
            }
        }

        trMonthRegex.find(datePart)?.let { m ->
            val (d, monthName, y) = m.destructured
            val month = trMonths[normalizeMonthToken(monthName)] ?: return@let null
            return runCatching { LocalDate.of(y.toInt(), month, d.toInt()) }.getOrNull()
        }

        val normalizedSerial = datePart.replace(',', '.')
        if (excelSerialRegex.matches(normalizedSerial)) {
            return parseExcelSerial(normalizedSerial.toDouble())
        }

        return null
    }

    fun looksLikeExcelSerial(value: String): Boolean =
        excelSerialRegex.matches(value.trim().replace(',', '.'))

    private fun normalizeMonthToken(name: String): String =
        name.lowercase()
            .replace('ı', 'i')
            .replace('ş', 's')
            .replace('ğ', 'g')
            .replace('ü', 'u')
            .replace('ö', 'o')
            .replace('ç', 'c')

    private fun parseExcelSerial(serial: Double): LocalDate? {
        if (serial < 1.0 || serial > 1_000_000.0) return null
        return runCatching {
            LocalDate.of(1899, 12, 30).plusDays(serial.toLong())
        }.getOrNull()
    }
}
