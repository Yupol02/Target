package com.yusufpolat.target.data.imports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanTaskCellSplitterTest {

    @Test
    fun `checkbox hücresi ayrı görevlere bölünür`() {
        val cell = "[ ] 05:30 Kalkış & Oda Havalandırma[ ] Yüz Yıkama & Yatak Toplama[ ] 25 Şınav"
        val items = PlanTaskCellSplitter.split(cell)
        assertTrue(items.size >= 3)
        assertTrue(items.any { it.contains("Kalkış") })
        assertTrue(items.any { it.contains("Yüz Yıkama") })
    }

    @Test
    fun `tek akademik görev bölünmeden kalır`() {
        val items = PlanTaskCellSplitter.split("Lin. Regresyon Ödevi")
        assertEquals(1, items.size)
        assertEquals("Lin. Regresyon Ödevi", items[0])
    }
}
