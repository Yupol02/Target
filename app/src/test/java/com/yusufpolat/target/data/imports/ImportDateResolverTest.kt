package com.yusufpolat.target.data.imports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ImportDateResolverTest {

    private val ref = LocalDate.of(2026, 6, 1) // Pazartesi

    @Test
    fun `göreceli bugün ve yarın`() {
        assertEquals(ref, ImportDateResolver.parse("bugün", ref))
        assertEquals(ref.plusDays(1), ImportDateResolver.parse("yarın", ref))
    }

    @Test
    fun `haftanın günü bugünle hizalanır`() {
        assertEquals(ref, ImportDateResolver.parse("Pazartesi", ref))
        assertEquals(ref.plusDays(2), ImportDateResolver.parse("Çarşamba", ref))
    }

    @Test
    fun `gün ofseti program başlangıcına göre`() {
        assertEquals(ref, ImportDateResolver.parse("Gün 1", ref))
        assertEquals(ref.plusDays(2), ImportDateResolver.parse("Gün 3", ref))
    }

    @Test
    fun `kısmi gün ay referans yılıyla tamamlanır`() {
        assertEquals(LocalDate.of(2026, 4, 12), ImportDateResolver.parse("12.04", ref))
    }

    @Test
    fun `sadece gün numarası referans ayında`() {
        assertEquals(LocalDate.of(2026, 6, 15), ImportDateResolver.parse("15", ref))
    }

    @Test
    fun `ISO ve Avrupa formatları`() {
        assertEquals(LocalDate.of(2026, 4, 12), ImportDateResolver.parse("2026-04-12", ref))
        assertEquals(LocalDate.of(2026, 4, 12), ImportDateResolver.parse("12.04.2026", ref))
    }

    @Test
    fun `datetime ön eki tarih kısmı alınır`() {
        assertEquals(LocalDate.of(2026, 4, 12), ImportDateResolver.parse("2026-04-12T08:30:00", ref))
    }

    @Test
    fun `geçersiz metin null`() {
        assertNull(ImportDateResolver.parse("bozuk-tarih", ref))
    }

    @Test
    fun `kategori adı tarih sayılmaz`() {
        assertNull(ImportDateResolver.parse("Spor", ref))
    }
}
