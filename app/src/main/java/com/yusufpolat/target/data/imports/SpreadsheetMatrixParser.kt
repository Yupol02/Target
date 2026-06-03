package com.yusufpolat.target.data.imports

import com.yusufpolat.target.data.db.TaskEntity
import com.yusufpolat.target.domain.DefaultCategoryWeights
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

data class SpreadsheetParseResult(
    val tasks: List<TaskEntity>,
    val skippedRowCount: Int,
)

/**
 * E-tablo matris formatı: ilk satır başlıklar; "Tarih" sütunu + kategori sütunları.
 * Her dolu hücre bir veya daha fazla görev içerebilir ([ ] ile ayrılmış maddeler).
 */
@Singleton
class SpreadsheetMatrixParser @Inject constructor() {

    fun parseBytes(bytes: ByteArray): Result<SpreadsheetParseResult> = runCatching {
        if (XlsxSpreadsheetDecoder.isXlsx(bytes)) {
            val rows = XlsxSpreadsheetDecoder.toTableRows(bytes)
            parseRows(rows)
        } else {
            parseText(SpreadsheetCsvDecoder.decode(bytes))
        }
    }

    internal fun parseText(rawText: String): SpreadsheetParseResult {
        SpreadsheetImportValidator.validateCsvText(rawText)
        val text = rawText.removePrefix("\uFEFF").trim()
        val delimiter = CsvTokenizer.detectDelimiter(text)
        val rows = CsvTokenizer.parseRows(text, delimiter).map { row ->
            row.map { ImportDateResolver.normalizeCell(it) }
        }.filter { row -> row.any { it.isNotBlank() } }
        return parseRows(rows)
    }

    internal fun parseRows(rows: List<List<String>>): SpreadsheetParseResult {
        if (rows.size < 2) {
            error("En az bir başlık ve bir veri satırı gerekli")
        }

        val matrixError = runCatching { parseMatrixFormat(rows) }
        val dataRowCount = rows.size - 1
        matrixError.getOrNull()?.let { result ->
            if (result.tasks.isNotEmpty()) return finalize(result, dataRowCount)
        }

        SpreadsheetRowParser.tryParse(rows)?.let { return finalize(it, dataRowCount) }

        throw matrixError.exceptionOrNull()
            ?: IllegalStateException("İçe aktarılacak görev bulunamadı")
    }

    private fun finalize(result: SpreadsheetParseResult, dataRowCount: Int = 0): SpreadsheetParseResult {
        val rawCount = result.tasks.size
        val valid = SpreadsheetImportValidator.filterValidTasks(result.tasks)
        SpreadsheetImportValidator.assertImportQuality(valid, rawCount)
        SpreadsheetImportValidator.assertMultiRowDateDistribution(valid, dataRowCount)
        return SpreadsheetParseResult(
            tasks = valid,
            skippedRowCount = result.skippedRowCount + (rawCount - valid.size),
        )
    }

    private fun parseMatrixFormat(rows: List<List<String>>): SpreadsheetParseResult {
        val rawHeaders = rows.first()
        val headers = rawHeaders.map { displayCategoryHeader(it).ifBlank { "Genel" } }
        val dataRows = rows.drop(1)

        if (!headers.any { isTarihColumn(it) }) {
            val inferred = inferDateColumnIndex(headers, dataRows)
            if (inferred == null) {
                error("Tarih sütunu bulunamadı. İlk satırda \"Tarih\" başlığı veya geçerli tarih sütunu gerekli.")
            }
        }

        val dateCol = resolveDateColumnIndex(headers, dataRows)
            ?: error("Tarih sütunu bulunamadı. İlk satırda \"Tarih\" başlığı kullanın.")

        val gunCol = headers.indexOfFirst { isGunColumn(it) }.takeIf { it >= 0 }

        val categoryColumns = headers.indices.filter { idx ->
            idx != dateCol &&
                idx != gunCol &&
                !isLikelyWeekdayLabel(headers[idx]) &&
                SpreadsheetImportValidator.isValidCategoryName(rawHeaders.getOrElse(idx) { headers[idx] })
        }
        if (categoryColumns.isEmpty()) {
            error("Görev sütunu bulunamadı. Tarih ve Gün dışında en az bir başlık sütunu doldurun.")
        }

        val tasks = mutableListOf<TaskEntity>()
        var skippedRows = 0
        val sortByDay = mutableMapOf<LocalDate, Int>()

        dataRows.forEach { row ->
            if (row.all { it.isBlank() }) return@forEach

            val padded = padRow(row, headers.size)
            val dayDate = MatrixRowDateResolver.resolve(padded, dateCol, gunCol)
            if (dayDate == null) {
                skippedRows++
                return@forEach
            }

            var tasksInRow = 0
            categoryColumns.forEach { colIdx ->
                val cellRaw = padded.getOrNull(colIdx)?.trim().orEmpty()
                if (cellRaw.isBlank()) return@forEach

                val category = displayCategoryHeader(rawHeaders.getOrElse(colIdx) { headers[colIdx] })
                    .ifBlank { "Genel" }
                val items = PlanTaskCellSplitter.split(cellRaw)

                items.forEach { itemText ->
                    if (!SpreadsheetImportValidator.isValidTaskText(itemText)) return@forEach

                    val sortOrder = sortByDay[dayDate] ?: 0
                    sortByDay[dayDate] = sortOrder + 1

                    tasks += TaskEntity(
                        id = 0L,
                        dayDate = dayDate,
                        category = category,
                        text = itemText,
                        time = null,
                        weight = DefaultCategoryWeights.weightFor(category).coerceIn(0.01f, 1f),
                        completed = false,
                        sortOrder = sortOrder,
                        sourceTag = SOURCE,
                    )
                    tasksInRow++
                }
            }

            if (tasksInRow == 0) {
                val planLine = padded.filter { it.isNotBlank() }.joinToString(" ")
                    .ifBlank { padded.joinToString("\t") }
                SpreadsheetTableRowsExtractor.parsePlanDataLine(planLine)?.let { planCells ->
                    for (colIdx in 2 until minOf(planCells.size, headers.size)) {
                        val cell = planCells[colIdx].trim()
                        if (cell.isBlank()) continue
                        val category = displayCategoryHeader(rawHeaders.getOrElse(colIdx) { headers[colIdx] })
                            .ifBlank { "Genel" }
                        PlanTaskCellSplitter.split(cell).forEach { itemText ->
                            if (!SpreadsheetImportValidator.isValidTaskText(itemText)) return@forEach
                            val sortOrder = sortByDay[dayDate] ?: 0
                            sortByDay[dayDate] = sortOrder + 1
                            tasks += TaskEntity(
                                id = 0L,
                                dayDate = dayDate,
                                category = category,
                                text = itemText,
                                time = null,
                                weight = DefaultCategoryWeights.weightFor(category).coerceIn(0.01f, 1f),
                                completed = false,
                                sortOrder = sortOrder,
                                sourceTag = SOURCE,
                            )
                            tasksInRow++
                        }
                    }
                }
            }

            if (tasksInRow == 0) skippedRows++
        }

        if (tasks.isEmpty()) {
            error(
                "Matris formatında geçerli görev bulunamadı" +
                    if (skippedRows > 0) " ($skippedRows satır atlandı)" else "",
            )
        }

        return SpreadsheetParseResult(tasks = tasks, skippedRowCount = skippedRows)
    }

    private fun resolveDateColumnIndex(headers: List<String>, dataRows: List<List<String>>): Int? {
        headers.indexOfFirst { isTarihColumn(it) }.takeIf { it >= 0 }?.let { return it }
        return inferDateColumnIndex(headers, dataRows)
    }

    private fun inferDateColumnIndex(headers: List<String>, dataRows: List<List<String>>): Int? {
        if (dataRows.isEmpty()) return null
        val colCount = headers.size
        val gunCol = headers.indexOfFirst { isGunColumn(it) }.takeIf { it >= 0 }
        var bestCol = -1
        var bestScore = 0
        for (col in 0 until colCount) {
            if (isGunColumn(headers[col])) continue
            val score = dataRows.count { row ->
                MatrixRowDateResolver.resolve(padRow(row, colCount), col, gunCol) != null
            }
            if (score > bestScore) {
                bestScore = score
                bestCol = col
            }
        }
        val threshold = (dataRows.size * 0.6f).toInt().coerceAtLeast(1)
        return if (bestScore >= threshold) bestCol else null
    }

    private fun padRow(row: List<String>, minSize: Int): List<String> =
        if (row.size >= minSize) row else row + List(minSize - row.size) { "" }

    companion object {
        const val SOURCE = "csv"
    }
}
