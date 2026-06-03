package com.yusufpolat.target.ui.zen

import android.content.Context
import android.content.ContextWrapper
import androidx.fragment.app.FragmentActivity

/** Compose [LocalContext] bazen [ContextWrapper] döner; [FragmentActivity] zincirde aranır. */
internal fun Context.findFragmentActivity(): FragmentActivity? {
    var current: Context? = this
    while (current != null) {
        if (current is FragmentActivity) return current
        current = (current as? ContextWrapper)?.baseContext
    }
    return null
}
