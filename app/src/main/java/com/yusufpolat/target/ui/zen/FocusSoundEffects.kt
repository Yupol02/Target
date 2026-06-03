package com.yusufpolat.target.ui.zen

import android.content.Context

/**
 * @deprecated [PomodoroSoundPlayer] kullanın.
 */
@Deprecated("Use PomodoroSoundPlayer")
object FocusSoundEffects {

    fun playWorkPhaseComplete(context: Context) {
        PomodoroSoundPlayer.playWorkPhaseComplete(context)
    }

    fun playBreakPhaseComplete(context: Context) {
        PomodoroSoundPlayer.playBreakPhaseComplete(context)
    }
}
