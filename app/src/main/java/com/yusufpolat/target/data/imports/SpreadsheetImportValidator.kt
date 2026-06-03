package com.yusufpolat.target.data.imports

import com.yusufpolat.target.data.db.TaskEntity
import java.time.LocalDate

/**
 * İçe aktarılan dosyanın gerçekten okunabilir CSV ve anlamlı görev metni içerdiğini doğrular.
 * .xlsx / ikili akışların "mojibake" görev olarak eklenmesini engeller.
 */
internal object SpreadsheetImportValidator {

    fun tryValidateCsvText(text: String): Boolean =
        runCatching { validateCsvText(text) }.isSuccess

    fun validateCsvText(text: String) {
        val sample = text.removePrefix("\uFEFF").trim()
        if (sample.isBlank()) error("Dosya boş")

        if (sample.contains('\uFFFD')) {
            error(INVALID_FILE_MESSAGE)
        }

        val lines = sample.lineSequence().take(30).toList()
        if (lines.size < 2) {
            error("CSV en az bir başlık ve bir veri satırı içermeli")
        }

        if (!sample.contains(',') && !sample.contains(';') && !sample.contains('\t')) {
            error(INVALID_FILE_MESSAGE)
        }

        val head = sample.take(12_000)
        val printableRatio = head.count { isPrintableCsvChar(it) }.toFloat() / head.length
        if (printableRatio < 0.88f) {
            error(INVALID_FILE_MESSAGE)
        }

        val headerLine = lines.first()
        val headerLetters = headerLine.count { it.isLetter() }
        if (headerLine.length > 8 && headerLetters < headerLine.length * 0.25f) {
            error(INVALID_FILE_MESSAGE)
        }
    }

    fun isValidTaskText(text: String): Boolean {
        val t = text.trim()
        if (t.length !in 2..1_500) return false
        if (t.contains('\uFFFD')) return false

        var lettersOrDigits = 0
        var weird = 0
        for (ch in t) {
            when {
                ch.isLetterOrDigit() -> lettersOrDigits++
                ch in " .,;:!?-'\"()[]/%+&@#=*_|–—" -> Unit
                ch == '\n' || ch == '\r' || ch == '\t' -> Unit
                ch.code < 32 -> weird++
                !isPrintableCsvChar(ch) -> weird++
            }
        }
        if (lettersOrDigits < 2) return false
        if (lettersOrDigits < t.length * 0.35f) return false
        if (weird > t.length * 0.08f) return false
        return true
    }

    /**
     * Kullanıcının dosyadaki sütun başlığı (ör. "Sabah Odak", "güne erken başlamak").
     * Sabit şablon adı gerekmez; yalnızca Tarih/Gün/hafta adı olmamalı.
     */
    fun isValidCategoryName(name: String): Boolean {
        val n = displayCategoryHeader(name)
        if (n.isEmpty() || n.length > 100) return false
        if (isTarihColumn(n)) return false
        if (isGunColumn(n)) return false
        if (isLikelyWeekdayLabel(n)) return false
        return n.count { it.isLetter() } >= 2
    }

    /** Matris hücresindeki tarih; PDF'de "12.04.2024 Pazar" gibi birleşik hücreleri de çözer. */
    fun parseStrictDateCell(raw: String): LocalDate? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        ImportDateCellParser.parse(trimmed)?.let { return it }
        ImportDateCellParser.parseLeadingDateLine(trimmed)?.first?.let { return it }
        return null
    }

    fun filterValidTasks(tasks: List<TaskEntity>): List<TaskEntity> =
        tasks.filter { task ->
            isValidCategoryName(task.category) && isValidTaskText(task.text)
        }

    fun assertImportQuality(tasks: List<TaskEntity>, rawCandidateCount: Int) {
        if (tasks.isEmpty()) {
            error(
                "Geçerli görev bulunamadı. Dosya bozuk olabilir veya Tarih sütunu tanınmadı. " +
                    "İlk satırda \"Tarih\" başlığı ve her satırda geçerli tarih (ör. 2026-06-01) kullanın.",
            )
        }
        if (rawCandidateCount > 0) {
            val ratio = tasks.size.toFloat() / rawCandidateCount
            if (ratio < 0.25f) {
                error(INVALID_FILE_MESSAGE)
            }
        }
        assertTasksBoundToPlausibleDates(tasks)
        val maxPerDay = tasks.groupBy { it.dayDate }.values.maxOfOrNull { it.size } ?: 0
        if (maxPerDay > 150) {
            error("Tek bir güne $maxPerDay görev bağlandı; tarih sütunu yanlış olabilir. Tarih sütununu kontrol edin.")
        }
    }

    /** İçe aktarılan görevlerin gerçek takvim tarihlerine bağlandığını doğrular. */
    fun assertTasksBoundToPlausibleDates(tasks: List<TaskEntity>) {
        require(tasks.isNotEmpty())
        require(tasks.all { it.dayDate.year in 2000..2100 }) {
            "Geçersiz yıl içeren görev var; tarih sütununu kontrol edin."
        }
    }

    /**
     * Birden fazla veri satırı varken tüm görevlerin tek güne düşmesi genelde yanlış tarih sütunudur.
     */
    fun assertMultiRowDateDistribution(
        tasks: List<TaskEntity>,
        parsedDataRowCount: Int,
    ) {
        if (parsedDataRowCount < 3 || tasks.size < 3) return
        val distinctDays = tasks.map { it.dayDate }.toSet().size
        if (distinctDays == 1) {
            error(
                "Tüm görevler tek güne (${tasks.first().dayDate}) yazıldı; " +
                    "muhtemelen yanlış sütun tarih olarak okundu. \"Tarih\" sütununu kontrol edin.",
            )
        }
    }

    private fun isPrintableCsvChar(c: Char): Boolean =
        c == '\n' || c == '\r' || c == '\t' || c.code in 32..126 ||
            c in "çğıöşüÇĞİÖŞÜâîûÂÎÛ"

    const val INVALID_FILE_MESSAGE =
        "Dosya geçerli bir CSV veya Excel (.xlsx) değil. " +
            ".xlsx seçin veya e-tabloyu CSV (UTF-8) olarak kaydedin."

}
