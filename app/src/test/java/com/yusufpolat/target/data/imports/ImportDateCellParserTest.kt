package com.yusufpolat.target.data.imports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ImportDateCellParserTest {

    @Test
    fun `türkçe ay adı tam hücrede çözülür`() {
        val date = ImportDateCellParser.parse("1 Haziran 2026")
        assertEquals(LocalDate.of(2026, 6, 1), date)
    }

    @Test
    fun `iso ve avrupa formatları çözülür`() {
        assertEquals(LocalDate.of(2026, 5, 25), ImportDateCellParser.parse("2026-05-25"))
        assertEquals(LocalDate.of(2026, 5, 25), ImportDateCellParser.parse("25.05.2026"))
    }

    @Test
    fun `excel seri numarası çözülür`() {
        // 2024-01-01 (Excel 1900 sistemi)
        val date = ImportDateCellParser.parse("45292")
        assertEquals(LocalDate.of(2024, 1, 1), date)
    }

    @Test
    fun `gün numarası tek başına tarih sayılmaz`() {
        assertNull(ImportDateCellParser.parse("3"))
    }

    @Test
    fun `satır başında tarih ve görev metni ayrılır`() {
        val (date, rest) = ImportDateCellParser.parseLeadingDateLine("2026-06-01 Sabah koşusu")!!
        assertEquals(LocalDate.of(2026, 6, 1), date)
        assertEquals("Sabah koşusu", rest)
    }
}
