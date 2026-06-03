package com.yusufpolat.target.data.imports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate

class SpreadsheetRowParserTest {

  @Test
  fun `satır bazlı CSV yedek parser`() {
    val csv = """
      text,category,date
      Sabah koşusu,Spor,2026-05-25
      Akşam meditasyonu,Mental,2026-05-26
    """.trimIndent()

    val rows = CsvTokenizer.parseRows(csv, ',')
    val result = SpreadsheetRowParser.tryParse(rows)
    assertNotNull(result)
    assertEquals(2, result!!.tasks.size)
    assertEquals("Sabah koşusu", result.tasks[0].text)
    assertEquals("Spor", result.tasks[0].category)
    assertEquals(LocalDate.of(2026, 5, 25), result.tasks[0].dayDate)
  }
}
