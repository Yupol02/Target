package com.yusufpolat.target.data.imports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MatrixFlexibleImportTest {

    private val parser = SpreadsheetMatrixParser()

    @Test
    fun `pdf birleşik tarih hücresi çözülür`() {
        assertEquals(
            LocalDate.of(2024, 4, 12),
            SpreadsheetImportValidator.parseStrictDateCell("12.04.2024 Pazar"),
        )
    }

    @Test
    fun `özel sütun başlığı kategori olarak kullanılır`() {
        val rows = listOf(
            listOf("Tarih", "Gün", "güne erken başlamak", "akşam odak"),
            listOf("01.10.2023", "Pazar", "Meditasyon", "Kitap"),
        )
        val result = parser.parseRows(rows)
        assertEquals(2, result.tasks.size)
        assertTrue(result.tasks.any { it.category == "güne erken başlamak" })
        assertTrue(result.tasks.any { it.category == "akşam odak" })
    }

    @Test
    fun `pdf tablo formatı 45 satır benzeri`() {
        val header = listOf(
            "Tarih", "Gün", "Sabah (06:00-08:00)", "Öğle (09:15-12:15)",
            "Akşamüstü (15:30-17:00)", "Sabah Rutini", "Fiziksel", "Mental", "Kültürel",
        )
        val row1 = listOf(
            "12.04.2024 Pazar", "", "Lin. Regresyon Ödevi", "Sınıflandırmaya Giriş",
            "Basit Python Projesi", "", "", "", "",
        )
        val row2 = listOf(
            "13.04.2024", "Pazartesi", "Support Vector Machine", "K-Means", "PCA", "", "", "", "",
        )
        val result = parser.parseRows(listOf(header, row1, row2))
        assertTrue(result.skippedRowCount == 0)
        assertTrue(result.tasks.size >= 5)
        assertTrue(result.tasks.any { it.category == "Sabah" })
        assertTrue(result.tasks.any { it.dayDate == LocalDate.of(2024, 4, 12) })
    }
}
