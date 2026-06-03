package com.yusufpolat.target.ui.zen

import com.yusufpolat.target.data.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanCategorySectionsTest {

    private fun task(id: Int, category: String, text: String = "görev$id"): Task =
        Task(
            id = id,
            entityId = id.toLong(),
            scheduleDayIndex = 0,
            category = category,
            text = text,
            time = null,
            completed = false,
        )

    @Test
    fun `Genel kategorili görev kendi bölümünde listelenir`() {
        val tasks = listOf(
            task(1, "Genel", "Alışveriş"),
            task(2, "Sabah Rutini", "Kalkış"),
        )

        val sections = buildPlanCategorySections(tasks)

        assertTrue(
            "Plan ekranı 'Genel' bölüm başlığı üretmeli",
            sections.any { (category, _) -> category == "Genel" },
        )
        val genelSection = sections.first { it.first == "Genel" }
        assertEquals(1, genelSection.second.size)
        assertEquals("Alışveriş", genelSection.second.single().text)
    }

    @Test
    fun `yalnızca görev listesinde bulunan kategoriler bölüm olur`() {
        val tasks = listOf(task(1, "Genel"))

        val sections = buildPlanCategorySections(tasks)

        assertEquals(listOf("Genel"), sections.map { it.first })
    }

    @Test
    fun `bilinmeyen kategori hardcoded listede olmasa da bölüm oluşturur`() {
        val tasks = listOf(task(1, "Özel Proje"))

        val sections = buildPlanCategorySections(tasks)

        assertEquals("Özel Proje", sections.single().first)
    }
}
