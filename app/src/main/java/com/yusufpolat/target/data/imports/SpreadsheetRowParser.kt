package com.yusufpolat.target.data.imports

import com.yusufpolat.target.data.db.TaskEntity
import com.yusufpolat.target.domain.DefaultCategoryWeights
import java.time.LocalDate

/**
 * Satır bazlı CSV (text, category, date sütunları) — matris formatı başarısız olunca yedek.
 */
internal object SpreadsheetRowParser {

    private val textHeaderKeys = setOf(
        "text", "task", "tasks", "gorev", "gorevler", "title", "baslik", "konu",
        "icerik", "aciklama", "description", "name", "ad", "isim",
    )

    private val categoryHeaderKeys = setOf(
        "category", "kategori", "type", "tur", "group", "grup", "alan", "bolum", "section",
    )

    fun tryParse(rows: List<List<String>>): SpreadsheetParseResult? {
        if (rows.size < 2) return null
        val headers = rows.first()
        val dataRows = rows.drop(1)
        val headerMap = detectRowHeaders(headers) ?: return null

        val tasks = mutableListOf<TaskEntity>()
        var skipped = 0
        val sortByDay = mutableMapOf<LocalDate, Int>()

        dataRows.forEach { row ->
            if (row.all { it.isBlank() }) return@forEach
            val padded = padRow(row, headers.size)

            val text = headerMap.textCol?.let { padded.getOrNull(it) }?.trim().orEmpty()
                .ifBlank { padded.firstOrNull { it.isNotBlank() }.orEmpty() }
            if (!SpreadsheetImportValidator.isValidTaskText(text)) {
                skipped++
                return@forEach
            }

            val rawDate = headerMap.dateCol?.let { padded.getOrNull(it) }?.trim()?.takeIf { it.isNotBlank() }
            val dayDate = when {
                rawDate == null -> null
                else -> SpreadsheetImportValidator.parseStrictDateCell(rawDate)
            }
            if (dayDate == null) {
                skipped++
                return@forEach
            }

            val category = headerMap.categoryCol?.let { padded.getOrNull(it) }?.trim()
                ?.takeIf { it.isNotBlank() && SpreadsheetImportValidator.isValidCategoryName(it) }
                ?: "Genel"
            val sortOrder = sortByDay[dayDate] ?: 0
            sortByDay[dayDate] = sortOrder + 1

            tasks += taskEntity(dayDate, category, text, sortOrder)
        }

        return if (tasks.isEmpty()) null else SpreadsheetParseResult(tasks, skipped)
    }

    private data class RowHeaderMap(
        val textCol: Int?,
        val dateCol: Int?,
        val categoryCol: Int?,
    )

    private fun detectRowHeaders(headers: List<String>): RowHeaderMap? {
        val normalized = headers.map { normalizeHeaderLabel(it) }
        var textCol: Int? = null
        var dateCol: Int? = null
        var categoryCol: Int? = null
        normalized.forEachIndexed { idx, key ->
            when {
                textCol == null && key in textHeaderKeys -> textCol = idx
                dateCol == null && isTarihColumn(headers[idx]) -> dateCol = idx
                categoryCol == null && key in categoryHeaderKeys -> categoryCol = idx
            }
        }
        return if (textCol != null && dateCol != null) {
            RowHeaderMap(textCol, dateCol, categoryCol)
        } else {
            null
        }
    }

    private fun taskEntity(dayDate: LocalDate, category: String, text: String, sortOrder: Int) =
        TaskEntity(
            id = 0L,
            dayDate = dayDate,
            category = category.ifBlank { "Genel" },
            text = text,
            time = null,
            weight = DefaultCategoryWeights.weightFor(category).coerceIn(0.01f, 1f),
            completed = false,
            sortOrder = sortOrder,
            sourceTag = SpreadsheetMatrixParser.SOURCE,
        )

    private fun padRow(row: List<String>, minSize: Int): List<String> =
        if (row.size >= minSize) row else row + List(minSize - row.size) { "" }
}
