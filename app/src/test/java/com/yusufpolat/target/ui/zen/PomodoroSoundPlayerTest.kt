package com.yusufpolat.target.ui.zen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PomodoroSoundPlayerTest {

    @Test
    fun `synthesized tone length matches ~550ms at 44100 Hz`() {
        val samples = PomodoroSoundPlayer.synthesizeTone(440.0)
        val expected = (44_100 * 0.550).toInt()
        assertEquals(expected, samples.size)
    }

    @Test
    fun `synthesized tone has non-zero amplitude in hold region`() {
        val samples = PomodoroSoundPlayer.synthesizeTone(528.0)
        val mid = samples.size / 2
        assertTrue(kotlin.math.abs(samples[mid].toInt()) > 100)
    }
}
