package com.yusufpolat.target.domain

import com.yusufpolat.target.data.Task
import org.junit.Assert.assertEquals
import org.junit.Test

class WeightedProgressCalculatorTest {

    private fun task(id: Int, weight: Float, completed: Boolean): Task =
        Task(
            id = id,
            entityId = id.toLong(),
            scheduleDayIndex = 0,
            category = "Genel",
            text = "t$id",
            time = null,
            completed = completed,
            weight = weight,
        )

    @Test
    fun `boş liste yüzde 0 döner`() {
        val r = WeightedProgressCalculator.forDay(emptyList())
        assertEquals(0, r.percent)
        assertEquals(0, r.totalCount)
    }

    @Test
    fun `tek görev tamamlanınca yüzde 100`() {
        val r = WeightedProgressCalculator.forDay(listOf(task(1, 0.2f, true)))
        assertEquals(100, r.percent)
    }

    @Test
    fun `ağırlıklı dağılım eşit sayım yerine ağırlık toplamını kullanır`() {
        val tasks = listOf(
            task(1, 0.22f, true),
            task(2, 0.05f, false),
            task(3, 0.05f, false),
            task(4, 0.05f, false),
        )
        val r = WeightedProgressCalculator.forDay(tasks)
        // Σdone = 0.22, Σall = 0.37 -> ~59
        assertEquals(59, r.percent)
    }

    @Test
    fun `xpAwardFor minimum 2 maksimum 30 döner`() {
        assertEquals(2, WeightedProgressCalculator.xpAwardFor(0.001f))
        assertEquals(30, WeightedProgressCalculator.xpAwardFor(0.99f))
        assertEquals(5, WeightedProgressCalculator.xpAwardFor(0.05f))
        assertEquals(22, WeightedProgressCalculator.xpAwardFor(0.22f))
    }
}
