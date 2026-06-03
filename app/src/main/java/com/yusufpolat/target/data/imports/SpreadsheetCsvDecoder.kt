package com.yusufpolat.target.data.imports

import java.nio.charset.Charset

/** CSV baytlarını UTF-8 veya Türkçe Windows kod sayfası ile metne çevirir. */
internal object SpreadsheetCsvDecoder {

    private val utf8 = Charsets.UTF_8
    private val windowsTurkish = Charset.forName("windows-1254")

    fun decode(bytes: ByteArray): String {
        require(bytes.isNotEmpty()) { "Dosya boş" }
        rejectKnownBinaryFormats(bytes)

        val utf8Text = bytes.toString(utf8).removePrefix("\uFEFF")
        if (SpreadsheetImportValidator.tryValidateCsvText(utf8Text)) return utf8Text

        val trText = bytes.toString(windowsTurkish).removePrefix("\uFEFF")
        if (SpreadsheetImportValidator.tryValidateCsvText(trText)) return trText

        error(SpreadsheetImportValidator.INVALID_FILE_MESSAGE)
    }

    private fun rejectKnownBinaryFormats(bytes: ByteArray) {
        if (AndroidXlsxDecoder.isXlsx(bytes)) return
        // Eski Excel .xls (OLE)
        if (bytes.size >= 8 &&
            bytes[0] == 0xD0.toByte() && bytes[1] == 0xCF.toByte() &&
            bytes[2] == 0x11.toByte() && bytes[3] == 0xE0.toByte()
        ) {
            error(SpreadsheetImportValidator.INVALID_FILE_MESSAGE)
        }
        val sample = bytes.take(1024)
        val nonPrintable = sample.count { b ->
            val u = b.toInt() and 0xFF
            u != 0x09 && u != 0x0A && u != 0x0D && (u < 0x20 || u == 0x7F)
        }
        if (sample.isNotEmpty() && nonPrintable > sample.size * 0.15f) {
            error(SpreadsheetImportValidator.INVALID_FILE_MESSAGE)
        }
    }
}
