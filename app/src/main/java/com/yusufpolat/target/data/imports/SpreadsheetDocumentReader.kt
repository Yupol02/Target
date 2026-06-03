package com.yusufpolat.target.data.imports

import android.content.Context
import android.net.Uri
import java.io.IOException
import java.nio.charset.Charset
import kotlin.text.Charsets

/**
 * Storage Access Framework üzerinden CSV dosyalarını bayt dizisine okur.
 */
object SpreadsheetDocumentReader {

    private val streamMimeFilters = listOf(
        "text/csv",
        "text/comma-separated-values",
        "text/plain",
        "application/csv",
        "text/*",
    )

    private const val VIRTUAL_FILE_USER_MESSAGE =
        "Bu dosya bulut üzerinde sanal formatta (Google Sheets / Drive). " +
            "Lütfen e-tabloyu CSV olarak indirin: Dosya → İndir → Virgülle ayrılmış değerler (.csv), " +
            "ardından indirdiğiniz .csv dosyasını seçin."

    @Throws(IOException::class)
    fun readBytes(context: Context, uri: Uri): ByteArray =
        SafBytesReader.readBytes(
            context = context,
            uri = uri,
            streamMimeFilters = streamMimeFilters,
            validate = ::validateCsvBytes,
            virtualFileMessage = VIRTUAL_FILE_USER_MESSAGE,
        )

    private fun validateCsvBytes(bytes: ByteArray): ByteArray {
        when {
            XlsxSpreadsheetDecoder.isXlsx(bytes) -> return bytes
            isLikelyCsvBytes(bytes) -> return bytes
            else -> throw IOException(SpreadsheetImportValidator.INVALID_FILE_MESSAGE)
        }
    }

    private fun isLikelyCsvBytes(bytes: ByteArray): Boolean =
        SpreadsheetImportValidator.tryValidateCsvText(
            bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF"),
        ) || SpreadsheetImportValidator.tryValidateCsvText(
            bytes.toString(Charset.forName("windows-1254")).removePrefix("\uFEFF"),
        )
}
