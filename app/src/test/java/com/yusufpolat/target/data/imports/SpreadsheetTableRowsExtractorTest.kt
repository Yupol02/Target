package com.yusufpolat.target.data.imports

import org.junit.Assert.assertTrue
import org.junit.Test

class SpreadsheetTableRowsExtractorTest {

    @Test
    fun `tek plan satırı matrise dönüşür`() {
        val line = "12.04.2026 Pazar Lin. Regresyon Ödevi Sınıflandırmaya Giriş Basit Python Projesi"
        val matrix = SpreadsheetTableRowsExtractor.tryExtractMatrixRows(line)
        requireNotNull(matrix)
        val result = SpreadsheetMatrixParser().parseRows(matrix)
        assertTrue(result.tasks.size >= 3)
    }

    @Test
    fun `birleşik plan satırı hücrelere ayrılır`() {
        val line = "12.04.2026 Pazar Lin. Regresyon Ödevi Sınıflandırmaya Giriş Basit Python Projesi " +
            "[ ] 05:30 Kalkış[ ] Yüz Yıkama[ ] 25 Şınav"
        val cells = SpreadsheetTableRowsExtractor.parsePlanDataLine(line)
        requireNotNull(cells)
        assertTrue(cells[0].contains("2026-04-12") || cells[0].contains("12.04.2026"))
        assertTrue(cells.any { it.contains("Lin. Regresyon", ignoreCase = true) })
        assertTrue(cells.any { it.contains("[ ]") })
    }
}
