package com.yusufpolat.target.data.imports

/**
 * RFC 4180 uyumlu CSV ayrıştırıcı. Tırnak içindeki virgül, satır sonu ve çift tırnak kaçışını korur.
 * ASLA `split(",")` kullanılmaz.
 */
internal object CsvTokenizer {

    fun detectDelimiter(text: String): Char {
        val firstFewLines = text.lineSequence().take(5).joinToString("\n")
        val candidates = listOf(',', ';', '\t', '|')
        val masked = stripQuotedSegments(firstFewLines)
        val counts = candidates.associateWith { ch -> masked.count { it == ch } }
        val best = counts.maxByOrNull { it.value }
        return if (best != null && best.value > 0) best.key else ','
    }

    fun parseRows(text: String, delimiter: Char): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                inQuotes -> {
                    if (c == '"') {
                        if (i + 1 < text.length && text[i + 1] == '"') {
                            field.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        field.append(c)
                    }
                }
                c == '"' -> inQuotes = true
                c == delimiter -> {
                    currentRow += field.toString()
                    field.setLength(0)
                }
                c == '\r' -> Unit
                c == '\n' -> {
                    currentRow += field.toString()
                    field.setLength(0)
                    rows += currentRow.toList()
                    currentRow.clear()
                }
                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow += field.toString()
            rows += currentRow.toList()
        }
        return rows
    }

    fun formatCell(value: String): String {
        if (value.any { needsQuoting(it) }) {
            return "\"${value.replace("\"", "\"\"")}\""
        }
        return value
    }

    private fun needsQuoting(c: Char): Boolean = c == ',' || c == '"' || c == '\n' || c == '\r'

    private fun stripQuotedSegments(text: String): String {
        val sb = StringBuilder()
        var inQuotes = false
        for (c in text) {
            if (c == '"') {
                inQuotes = !inQuotes
                continue
            }
            if (!inQuotes) sb.append(c)
        }
        return sb.toString()
    }
}
