package com.yusufpolat.target.data.imports

import org.kxml2.io.KXmlParser
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

/**
 * Android XmlPullParser ile .xlsx okur (StAX / fastexcel gerekmez).
 * TEXT olaylarında etiket adı güvenilir olmadığı için aktif etiket yığını kullanılır.
 */
internal object AndroidXlsxDecoder {

    private val sheetPathRegex = Regex("""xl/worksheets/sheet\d+\.xml""", RegexOption.IGNORE_CASE)

    fun isXlsx(bytes: ByteArray): Boolean =
        bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte()

    fun toTableRows(bytes: ByteArray): List<List<String>> {
        val zipEntries = readZipEntries(bytes)
        val sharedStrings = zipEntries["xl/sharedStrings.xml"]?.let { parseSharedStrings(it) }
            ?: emptyList()

        val sheetPaths = zipEntries.keys
            .filter { sheetPathRegex.matches(it) }
            .sortedBy { sheetSortKey(it) }

        if (sheetPaths.isEmpty()) {
            error("Excel dosyasında çalışma sayfası bulunamadı")
        }

        var lastError: Exception? = null
        for (path in sheetPaths) {
            val sheetBytes = zipEntries[path] ?: continue
            runCatching {
                val rows = parseSheet(sheetBytes, sharedStrings)
                return buildTable(rows)
            }.onFailure { lastError = it as? Exception ?: Exception(it.message) }
        }

        throw lastError ?: IllegalStateException("Excel sayfası okunamadı")
    }

    fun toDelimitedText(bytes: ByteArray): String =
        toTableRows(bytes).joinToString("\n") { row ->
            row.joinToString(",") { CsvTokenizer.formatCell(it) }
        }

    private fun readZipEntries(bytes: ByteArray): Map<String, ByteArray> {
        val map = linkedMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry: ZipEntry? = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    map[entry.name] = zip.readBytes()
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return map
    }

    private fun sheetSortKey(path: String): Int =
        Regex("""sheet(\d+)\.xml""", RegexOption.IGNORE_CASE)
            .find(path)?.groupValues?.get(1)?.toIntOrNull() ?: 0

    private fun buildTable(rows: List<MutableMap<Int, String>>): List<List<String>> {
        if (rows.isEmpty()) {
            error("Excel dosyasında okunabilir sayfa bulunamadı")
        }

        val maxCol = rows.maxOf { row -> row.keys.maxOrNull() ?: 0 }
        val table = rows
            .map { rowMap -> (0..maxCol).map { col -> rowMap[col].orEmpty() } }
            .filter { row -> row.any { it.isNotBlank() } }

        if (table.size < 2) {
            error(
                "Excel dosyasında en az bir başlık ve bir veri satırı olmalı " +
                    "(okunan satır: ${table.size})",
            )
        }
        return table
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val out = mutableListOf<String>()
        val parser = newPullParser(ByteArrayInputStream(bytes))
        var event = parser.eventType
        var depthTag: String? = null
        val current = StringBuilder()

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    depthTag = parser.localTag()
                    if (depthTag == "si") current.clear()
                }
                XmlPullParser.TEXT -> if (depthTag == "t") current.append(parser.text.orEmpty())
                XmlPullParser.END_TAG -> {
                    if (parser.localTag() == "si") out += current.toString()
                    depthTag = null
                }
            }
            event = parser.next()
        }
        return out
    }

    private fun parseSheet(
        bytes: ByteArray,
        sharedStrings: List<String>,
    ): List<MutableMap<Int, String>> {
        val rows = mutableListOf<MutableMap<Int, String>>()
        val parser = newPullParser(ByteArrayInputStream(bytes))
        var event = parser.eventType

        var currentRow: MutableMap<Int, String>? = null
        var nextFallbackCol = 0
        var cellCol = 0
        var cellType: String? = null
        var depthTag: String? = null
        var valueBuilder: StringBuilder? = null
        var inlineBuilder: StringBuilder? = null
        var inInline = false

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    depthTag = parser.localTag()
                    when (depthTag) {
                        "row" -> {
                            currentRow = mutableMapOf()
                            nextFallbackCol = 0
                        }
                        "c" -> {
                            cellType = parser.getAttributeValue(null, "t")
                            val ref = parser.getAttributeValue(null, "r").orEmpty()
                            cellCol = if (ref.isNotEmpty()) {
                                columnIndexFromRef(ref)
                            } else {
                                val col = nextFallbackCol
                                nextFallbackCol++
                                col
                            }
                            valueBuilder = null
                            inlineBuilder = null
                            inInline = false
                        }
                        "is" -> inInline = true
                        "v" -> valueBuilder = StringBuilder()
                        "t" -> {
                            if (cellType == "inlineStr" || inInline) {
                                inlineBuilder = StringBuilder()
                            }
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    val text = parser.text.orEmpty()
                    when (depthTag) {
                        "v" -> valueBuilder?.append(text)
                        "t" -> inlineBuilder?.append(text)
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.localTag()) {
                        "is" -> inInline = false
                        "c" -> {
                            val resolved = resolveCellValue(
                                cellType,
                                valueBuilder?.toString(),
                                inlineBuilder?.toString(),
                                sharedStrings,
                            )
                            currentRow?.set(cellCol, resolved)
                        }
                        "row" -> {
                            currentRow?.let { if (it.isNotEmpty()) rows += it }
                            currentRow = null
                        }
                    }
                    depthTag = null
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun resolveCellValue(
        cellType: String?,
        valueText: String?,
        inlineText: String?,
        sharedStrings: List<String>,
    ): String {
        inlineText?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }

        val raw = valueText?.trim().orEmpty()
        if (raw.isEmpty()) return ""

        when (cellType) {
            "s", "str" -> {
                val idx = raw.toIntOrNull() ?: return raw
                return sharedStrings.getOrNull(idx).orEmpty()
            }
            "inlineStr" -> return raw
        }

        ImportDateCellParser.parse(raw)?.let { return it.toString() }
        return raw
    }

    private fun columnIndexFromRef(ref: String): Int {
        if (ref.isEmpty()) return 0
        var col = 0
        for (ch in ref) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
            } else {
                break
            }
        }
        return (col - 1).coerceAtLeast(0)
    }

    private fun XmlPullParser.localTag(): String {
        val n = name ?: return ""
        return if (':' in n) n.substringAfter(':') else n
    }

    private fun newPullParser(input: InputStream): XmlPullParser =
        KXmlParser().apply { setInput(input, "UTF-8") }
}
