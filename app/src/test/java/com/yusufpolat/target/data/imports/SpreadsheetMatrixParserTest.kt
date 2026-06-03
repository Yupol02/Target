package com.yusufpolat.target.data.imports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SpreadsheetMatrixParserTest {

    private val parser = SpreadsheetMatrixParser()

    @Test
    fun `matris formatında her dolu hücre ayrı görev`() {
        val csv = """
            Tarih,Gün,Sabah Odak,Fiziksel Disiplin
            2026-05-25,1,"[ ] Sudoku, [ ] Diş fırçalama",Koşu 5 km
            2026-05-26,2,,Stretching
        """.trimIndent()

        val result = parser.parseText(csv)
        assertEquals(4, result.tasks.size)

        val day1 = result.tasks.filter { it.dayDate == LocalDate.of(2026, 5, 25) }
        assertEquals(3, day1.size)
        assertTrue(day1.any { it.category == "Sabah Odak" && it.text.contains("Sudoku") })
        assertTrue(day1.any { it.category == "Fiziksel Disiplin" && it.text.contains("Koşu") })

        val day2 = result.tasks.filter { it.dayDate == LocalDate.of(2026, 5, 26) }
        assertEquals(1, day2.size)
        assertEquals("Fiziksel Disiplin", day2[0].category)
    }

    @Test
    fun `geçersiz tarihli satır atlanır uygulama çökmez`() {
        val csv = """
            Tarih,Sabah Odak
            bozuk-tarih,Görev
            2026-05-25,Geçerli görev
        """.trimIndent()

        val result = parser.parseText(csv)
        assertEquals(1, result.tasks.size)
        assertEquals(1, result.skippedRowCount)
        assertEquals("Geçerli görev", result.tasks[0].text)
    }

    @Test
    fun `avrupa tarih formatı matriste çözülür`() {
        val csv = """
            Tarih,Sabah Odak
            25.05.2026,Sabah koşusu
        """.trimIndent()
        val result = parser.parseText(csv)
        assertEquals(1, result.tasks.size)
        assertEquals(LocalDate.of(2026, 5, 25), result.tasks[0].dayDate)
    }

    @Test
    fun `türkçe tarih sütunu ile görevler farklı günlere yazılır`() {
        val csv = """
            Tarih,Sabah Odak
            1 Haziran 2026,Koşu
            2 Haziran 2026,Stretching
            3 Haziran 2026,Meditasyon
        """.trimIndent()

        val result = parser.parseText(csv)
        assertEquals(3, result.tasks.size)
        assertEquals(3, result.tasks.map { it.dayDate }.toSet().size)
        assertEquals(LocalDate.of(2026, 6, 1), result.tasks[0].dayDate)
        assertEquals(LocalDate.of(2026, 6, 3), result.tasks[2].dayDate)
    }

    @Test
    fun `excel seri tarih hücresi çözülür`() {
        val csv = """
            Tarih,Görev
            45292,Sabah koşusu
        """.trimIndent()
        val result = parser.parseText(csv)
        assertEquals(1, result.tasks.size)
        assertEquals(LocalDate.of(2024, 1, 1), result.tasks[0].dayDate)
    }

    @Test
    fun `tırnak içi virgül korunur`() {
        val rows = CsvTokenizer.parseRows("a,\"b,c\"\n", ',')
        assertEquals(2, rows[0].size)
        assertEquals("b,c", rows[0][1])
    }
}
