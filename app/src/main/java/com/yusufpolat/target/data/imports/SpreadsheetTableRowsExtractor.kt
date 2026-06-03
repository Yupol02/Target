package com.yusufpolat.target.data.imports

/**
 * PDF / yapıştırılmış metinden matris satırları çıkarır.
 */
internal object SpreadsheetTableRowsExtractor {

    fun tryExtractMatrixRows(text: String): List<List<String>>? {
        val lines = mergePlanContinuationLines(
            text.lines()
                .map { it.trim() }
                .filter { it.isNotBlank() },
        )
        if (lines.isEmpty()) return null
        if (lines.size == 1) {
            return tryExtractSinglePlanRow(lines.first())
        }

        val headerIdx = lines.indexOfFirst { line -> isPlanTableHeaderLine(line) }
        if (headerIdx >= 0) {
            val rawRows = lines.drop(headerIdx)
                .map { splitTableRow(it) }
                .filter { row -> row.any { it.isNotBlank() } }
            if (rawRows.size < 2) return null

            val headerRow = rawRows.first()
            val dataRows = rawRows.drop(1).filter { row -> rowLooksLikePlanData(row) }
            if (dataRows.isEmpty()) return null

            val table = listOf(headerRow) + dataRows
            if (table.first().size >= 3) return table
        }

        return tryExtractByDateLines(lines)
    }

    private fun tryExtractSinglePlanRow(line: String): List<List<String>>? {
        val row = parsePlanDataLine(line) ?: return null
        val filled = row.count { it.isNotBlank() }
        if (filled < 3 || row.getOrNull(2).isNullOrBlank()) return null

        return listOf(defaultPlanHeader(row.size)) + listOf(padCells(row, defaultPlanHeader(row.size).size))
    }

    /** Başlık satırı kayıpsa: tarih ile başlayan satırları tablo satırı say. */
    private fun tryExtractByDateLines(lines: List<String>): List<List<String>>? {
        val parsed = lines.mapNotNull { line -> parsePlanDataLine(line) }
            .filter { row ->
                val filled = row.count { it.isNotBlank() }
                filled >= 3 && row.getOrNull(2)?.isNotBlank() == true
            }
        if (parsed.size < 2) return null

        val maxCols = parsed.maxOf { it.size }
        val headerLine = lines.firstOrNull { isPlanTableHeaderLine(it) }
        val header = headerLine?.let { splitTableRow(it) } ?: defaultPlanHeader(maxCols)
        val normalizedHeader = padCells(header, maxCols)
        val dataRows = parsed.map { padCells(it, maxCols) }
        return listOf(normalizedHeader) + dataRows
    }

    private fun isPlanTableHeaderLine(line: String): Boolean {
        val lower = line.lowercase()
        return splitTableRow(line).any { isTarihColumn(it) } ||
            (
                lower.contains("tarih") &&
                    (
                        lower.contains("gün") || lower.contains("gun") ||
                            lower.contains("oturum") || lower.contains("rutin") ||
                            lower.contains("disiplin") || lower.contains("kapat")
                        )
                )
    }

    private fun rowLooksLikePlanData(row: List<String>): Boolean =
        MatrixRowDateResolver.resolve(row, 0, null) != null

    private fun defaultPlanHeader(columnCount: Int): List<String> {
        val base = listOf(
            "Tarih", "Gün", "Sabah Oturumu", "Öğle Uygulama", "Akşamüstü",
            "Sabah Rutini", "Fiziksel Disiplin", "Mental Temizlik", "Günü Kapatma",
        )
        return padCells(base, columnCount.coerceAtLeast(base.size))
    }

    /**
     * "12.04.2026 Pazar Lin. Regresyon ... [ ] 05:30 ..." → hücre listesi.
     */
    internal fun parsePlanDataLine(line: String): List<String>? {
        val leading = ImportDateCellParser.parseLeadingDateLine(line) ?: return null
        val (date, rest) = leading
        var body = rest.trim()

        val gun = body.substringBefore(' ').trim()
        val gunCell = if (isLikelyWeekdayLabel(gun)) {
            body = body.removePrefix(gun).trim()
            gun
        } else {
            ""
        }

        val cells = mutableListOf<String>()
        cells += date.toString()
        cells += gunCell

        val checkIdx = body.indexOf("[ ]")
        if (checkIdx < 0) {
            val academicParts = splitAcademicCells(body)
            if (academicParts.isEmpty() && body.isNotBlank()) {
                cells += body
            } else {
                cells.addAll(academicParts)
            }
            while (cells.size < 5) cells += ""
            return padCells(cells, 9)
        }

        val academicPart = body.substring(0, checkIdx).trim()
        val routinePart = body.substring(checkIdx)

        cells.addAll(splitAcademicCells(academicPart))
        while (cells.size < 5) cells += ""

        cells.addAll(splitRoutineCells(routinePart))
        return padCells(cells, 9)
    }

    private fun splitAcademicCells(academic: String): List<String> =
        AcademicCellSplitter.split(academic)

    private fun splitRoutineCells(routine: String): List<String> {
        if (routine.isBlank()) return List(4) { "" }
        val markers = Regex("""(?=\[\s*[xX ]?\s*\])""")
            .split(routine)
            .map { it.trim() }
            .filter { it.contains("[") }

        if (markers.isNotEmpty()) {
            val columns = when {
                markers.size <= 4 -> markers.toMutableList()
                else -> {
                    val cols = mutableListOf<String>()
                    cols += markers.take(3)
                    cols += markers.drop(3).joinToString(" ")
                    cols
                }
            }
            while (columns.size < 4) columns += ""
            return columns.take(4)
        }
        return listOf(routine, "", "", "")
    }

    internal fun splitTableRow(line: String): List<String> {
        if (line.contains('\t')) {
            return line.split('\t').map { ImportDateResolver.normalizeCell(it.trim()) }
        }
        val byMultiSpace = line.split(Regex("""\s{2,}"""))
            .map { ImportDateResolver.normalizeCell(it.trim()) }
            .filter { it.isNotEmpty() }
        if (byMultiSpace.size >= 3) return byMultiSpace

        if (',' in line && !line.contains("http")) {
            val csvAttempt = CsvTokenizer.parseRows(line + "\n", ',').firstOrNull()
            if (csvAttempt != null && csvAttempt.size >= 3) {
                return csvAttempt.map { ImportDateResolver.normalizeCell(it) }
            }
        }

        parsePlanDataLine(line)?.let { return it }

        return byMultiSpace
    }

    private fun padCells(cells: List<String>, size: Int): List<String> =
        if (cells.size >= size) cells.take(size)
        else cells + List(size - cells.size) { "" }

    /**
     * PDF'de rutin sütunları bazen tarih satırının alt satırına düşer; tek plan satırında birleştir.
     */
    private fun mergePlanContinuationLines(lines: List<String>): List<String> {
        if (lines.isEmpty()) return lines

        val merged = mutableListOf<String>()
        var current: String? = null

        fun flush() {
            current?.let { merged += it }
            current = null
        }

        for (line in lines) {
            val hasLeadingDate = ImportDateCellParser.parseLeadingDateLine(line) != null
            val isHeader = isPlanTableHeaderLine(line)

            when {
                isHeader -> {
                    flush()
                    merged += line
                }
                hasLeadingDate -> {
                    flush()
                    current = line
                }
                current != null && isPlanContinuation(line) -> {
                    current = "$current $line"
                }
                else -> {
                    flush()
                    merged += line
                }
            }
        }
        flush()
        return merged
    }

    private fun isPlanContinuation(line: String): Boolean {
        if (line.contains('|') && line.contains('[')) return true
        if (line.contains("[ ]")) return true
        if (ImportCheckboxSymbols.normalizeCheckboxes(line).contains("[ ]")) return true
        if (line.length > 80 &&
            ImportDateCellParser.parseLeadingDateLine(line) == null &&
            Regex("""\d{1,2}:\d{2}""").containsMatchIn(line)
        ) {
            return true
        }
        return false
    }
}
