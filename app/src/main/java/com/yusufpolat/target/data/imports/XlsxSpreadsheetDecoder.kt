package com.yusufpolat.target.data.imports

/** .xlsx (Excel) → tablo satırları. */
internal object XlsxSpreadsheetDecoder {
    fun isXlsx(bytes: ByteArray): Boolean = AndroidXlsxDecoder.isXlsx(bytes)
    fun toTableRows(bytes: ByteArray): List<List<String>> = AndroidXlsxDecoder.toTableRows(bytes)
    fun toDelimitedText(bytes: ByteArray): String = AndroidXlsxDecoder.toDelimitedText(bytes)
}
