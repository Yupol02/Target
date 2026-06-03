package com.yusufpolat.target.ui.gamification

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import com.yusufpolat.target.gamification.BadgeTier

/**
 * Procedural Gamification Engine'in dokunsal "ses" sistemi.
 *
 *  - Bronze: hafif klik (CONTEXT_CLICK)
 *  - Silver: confirm
 *  - Gold: gesture-end
 *  - Platinum: long-press
 *  - Diamond: long-press + reject (çift darbe) → "epik" hissi.
 *
 *  CONFIRM API 30+ ile geldi; öncesinde graceful fallback.
 */
object GamificationHaptics {

    fun tierUpgrade(view: View, tier: BadgeTier) {
        when (tier) {
            BadgeTier.NONE -> Unit
            BadgeTier.BRONZE -> view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            BadgeTier.SILVER -> performConfirmCompat(view)
            BadgeTier.GOLD -> view.performHapticFeedback(HapticFeedbackConstants.GESTURE_END)
            BadgeTier.PLATINUM -> view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            BadgeTier.DIAMOND -> {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                view.postDelayed({
                    performRejectCompat(view)
                }, 90L)
            }
        }
    }

    fun cardOpen(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    fun cardFlip(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** XP rolling animasyonu için periyodik mikro-tıklama (rolling-number). */
    fun tickIfTouch(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    private fun performConfirmCompat(view: View) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
    }

    private fun performRejectCompat(view: View) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view.performHapticFeedback(HapticFeedbackConstants.REJECT)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }
}
