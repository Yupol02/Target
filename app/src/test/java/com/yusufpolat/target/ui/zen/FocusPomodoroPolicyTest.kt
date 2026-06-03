package com.yusufpolat.target.ui.zen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusPomodoroPolicyTest {

    @Test
    fun longBreak_everyFourthSession() {
        assertFalse(FocusPomodoroPolicy.isLongBreakCycle(1))
        assertFalse(FocusPomodoroPolicy.isLongBreakCycle(3))
        assertTrue(FocusPomodoroPolicy.isLongBreakCycle(4))
        assertTrue(FocusPomodoroPolicy.isLongBreakCycle(8))
    }

    @Test
    fun longBreakDerivedFromShort() {
        assertEquals(15, FocusPomodoroPolicy.longBreakMinutesFromShort(5))
    }

    @Test
    fun breakPhase_usesLongAfterFourth() {
        val short = 5
        val long = 15
        assertEquals(short, FocusPomodoroPolicy.breakMinutesForPhase(FocusSessionPhase.BREAK, 3, short, long))
        assertEquals(long, FocusPomodoroPolicy.breakMinutesForPhase(FocusSessionPhase.BREAK, 4, short, long))
    }
}
