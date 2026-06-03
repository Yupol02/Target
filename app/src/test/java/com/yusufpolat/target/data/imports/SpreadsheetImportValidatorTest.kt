package com.yusufpolat.target.data.imports

import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SpreadsheetImportValidatorTest {

    @Test
    fun `geçerli csv metni kabul edilir`() {
        val csv = "Tarih,Sabah Odak\n2026-05-25,Koşu\n"
        assertTrue(SpreadsheetImportValidator.tryValidateCsvText(csv))
        assertTrue(SpreadsheetImportValidator.isValidTaskText("Sabah koşusu"))
    }

    @Test
    fun `ikili mojibake metni reddedilir`() {
        val garbage = "PK\u0003\u0004" + "".repeat(200) + ",,,,," + "".repeat(500)
        assertFalse(SpreadsheetImportValidator.tryValidateCsvText(garbage))
        assertFalse(SpreadsheetImportValidator.isValidTaskText(garbage.take(200)))
    }

    @Test
    fun `xlsx baytları decode aşamasında reddedilir`() {
        val xlsx = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x00, 0x00)
        assertThrows(Exception::class.java) {
            SpreadsheetCsvDecoder.decode(xlsx)
        }
    }
}
