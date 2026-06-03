package com.yusufpolat.target.data.imports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SpreadsheetMatrixParserUserPlanTest {

    private val parser = SpreadsheetMatrixParser()

    @Test
    fun `örnek plan tablosu çoklu görev ve tarih üretir`() {
        val row = listOf(
            "12.04.2026",
            "Pazar",
            "Lin. Regresyon Ödevi",
            "Sınıflandırmaya Giriş",
            "Basit Python Projesi",
            "[ ] 05:30 Kalkış[ ] Yüz Yıkama",
            "[ ] 75 Şınav",
            "[ ] Dopamin Detoksu",
            "[ ] 15 Sayfa Kitap",
        )
        val headers = listOf(
            "Tarih",
            "Gün",
            "Sabah Odak (06:00-08:00)",
            "Öğle Uygulama",
            "Akşamüstü",
            "Sabah Rutini",
            "Fiziksel Disiplin",
            "Mental Temizlik",
            "Kültürel Kapanış",
        )
        val result = parser.parseRows(listOf(headers, row))

        assertTrue(result.tasks.size >= 8)
        assertEquals(LocalDate.of(2026, 4, 12), result.tasks.first().dayDate)
        assertTrue(result.tasks.any { it.category.contains("Sabah Odak", ignoreCase = true) })
        assertTrue(result.tasks.any { it.text.contains("Lin. Regresyon", ignoreCase = true) })
        assertTrue(result.tasks.any { it.text.contains("Kalkış", ignoreCase = true) })
        assertTrue(result.tasks.any { it.text.contains("Yüz Yıkama", ignoreCase = true) })
    }
}
