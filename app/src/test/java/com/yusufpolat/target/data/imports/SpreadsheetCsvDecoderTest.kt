package com.yusufpolat.target.data.imports

import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SpreadsheetCsvDecoderTest {

  @Test
  fun `xlsx ikili dosya reddedilir`() {
    val xlsxHeader = byteArrayOf(0x50, 0x4B, 0x03, 0x04)
    assertThrows(Exception::class.java) {
      SpreadsheetCsvDecoder.decode(xlsxHeader)
    }
  }

  @Test
  fun `utf8 csv okunur`() {
    val text = SpreadsheetCsvDecoder.decode("Tarih,Görev\n2026-05-25,Test\n".toByteArray())
    assertTrue(text.contains("Tarih"))
  }
}
