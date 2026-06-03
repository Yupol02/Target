package com.yusufpolat.target.domain.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AdvancedAnalyticsEngineTest {

    @Test
    fun compute_emptyTasks_returnsEmptyState() {
        val state = AdvancedAnalyticsEngine.compute(tasks = emptyList(), today = LocalDate.of(2026, 6, 1))
        assertFalse(state.isReady)
        assertEquals(0, state.heatmap.totalTasks)
        assertTrue(state.correlations.isEmpty())
        assertEquals(MomentumState.Idle, state.momentum)
    }
}
