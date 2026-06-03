package com.yusufpolat.target.ui.zen

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

/**
 * Rahatsız etme (DND) ile odak deneyimini destekler.
 * Uygulama DND açmadan önce mevcut filtreyi saklar; oturum bitince veya uygulama durunca geri yükler.
 */
object FocusModeHelper {

    private var filterBeforeOurDnd: Int? = null

    fun isNotificationPolicyAccessGranted(context: Context): Boolean {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return false
        return nm.isNotificationPolicyAccessGranted
    }

    fun openNotificationPolicySettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    /**
     * DND (hiçbir bildirim) açar; yalnızca ilk başarılı çağrıda önceki [NotificationManager.getCurrentInterruptionFilter] saklanır.
     */
    fun tryEnableDoNotDisturb(context: Context): Boolean {
        val nm = context.applicationContext.getSystemService(NotificationManager::class.java) ?: return false
        if (!nm.isNotificationPolicyAccessGranted) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (filterBeforeOurDnd == null) {
                filterBeforeOurDnd = nm.currentInterruptionFilter
            }
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)
            return true
        }
        return false
    }

    /**
     * Odak oturumu kapandığında veya uygulama arka plana alındığında çağırın.
     * Yalnızca bizim açtığımız DND için saklanan filtreye döner.
     */
    fun restoreNotificationFilterAfterFocusSession(context: Context) {
        val nm = context.applicationContext.getSystemService(NotificationManager::class.java) ?: return
        val prev = filterBeforeOurDnd ?: return
        filterBeforeOurDnd = null
        if (!nm.isNotificationPolicyAccessGranted) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching { nm.setInterruptionFilter(prev) }
        }
    }
}
