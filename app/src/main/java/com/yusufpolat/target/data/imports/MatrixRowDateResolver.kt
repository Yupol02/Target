package com.yusufpolat.target.data.imports

import java.time.LocalDate

/** Matris satırında tarihi bulur (PDF hizalama hatalarına toleranslı). */
internal object MatrixRowDateResolver {

    fun resolve(
        row: List<String>,
        preferredDateCol: Int = 0,
        gunCol: Int? = null,
    ): LocalDate? {
        if (row.isEmpty()) return null

        val columnsToTry = buildList {
            add(preferredDateCol)
            add(0)
            add(1)
            add(2)
            if (gunCol != null) add(gunCol)
        }.distinct().filter { it in row.indices && it >= 0 }

        for (col in columnsToTry) {
            parseCell(row[col])?.let { return it }
        }

        val head = row.take(3).joinToString(" ").trim()
        parseCell(head)?.let { return it }

        return ImportDateCellParser.parseLeadingDateLine(
            row.joinToString("\t").replace('\t', ' '),
        )?.first
    }

    private fun parseCell(raw: String): LocalDate? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        SpreadsheetImportValidator.parseStrictDateCell(trimmed)?.let { return it }
        return null
    }
}
