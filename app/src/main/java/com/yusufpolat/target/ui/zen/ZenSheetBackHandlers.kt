@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package com.yusufpolat.target.ui.zen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheetDefaults
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

/**
 * Form sheet'lerinde sistem geri tuşunu biz yönetiriz.
 * Varsayılan `true` iken Material3 geri basımında doğrudan [onDismissRequest] çağırır;
 * IME kapatma BackHandler'larımıza ulaşmaz (event bubbling).
 */
val ZenModalFormSheetProperties: ModalBottomSheetProperties = ModalBottomSheetDefaults.properties(
    shouldDismissOnBackPress = false,
)

@Composable
fun rememberZenSheetInputFocus(): MutableState<Boolean> = remember { mutableStateOf(false) }

private fun hasAnyInputFocus(states: List<MutableState<Boolean>>): Boolean =
    states.any { it.value }

private fun shouldConsumeBackForIme(
    imeVisible: Boolean,
    inputFocusStates: List<MutableState<Boolean>>,
): Boolean = imeVisible || hasAnyInputFocus(inputFocusStates)

/**
 * Klavye açıkken veya metin alanı odaktayken geri olayını tüketir.
 */
@Composable
fun ZenSheetImeBackHandler(
    inputFocusStates: List<MutableState<Boolean>>,
    focusManager: FocusManager = LocalFocusManager.current,
) {
    val imeVisible = WindowInsets.isImeVisible
    val consumeBack = shouldConsumeBackForIme(imeVisible, inputFocusStates)
    val focusManagerState = rememberUpdatedState(focusManager)
    val keyboardController = LocalSoftwareKeyboardController.current
    val keyboardRef = rememberUpdatedState(keyboardController)
    BackHandler(enabled = consumeBack) {
        focusManagerState.value.clearFocus()
        keyboardRef.value?.hide()
    }
}

/**
 * Klavye kapalıyken sheet geri davranışı (çıkış / onay).
 *
 * Yalnızca [WindowInsets.isImeVisible] ile kapalıdır; metin odağı ([inputFocused])
 * klavye kapandıktan sonra da true kalabilir — o durumda ikinci geri yine burada
 * işlenmeli (1. geri = klavye, 2. geri = sheet).
 */
@Composable
fun ZenSheetDismissBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    val imeVisible = WindowInsets.isImeVisible
    BackHandler(enabled = enabled && !imeVisible, onBack = onBack)
}

/**
 * Sheet içeriğinin sonunda çağırın — IME geri + sheet kapatma tek noktada.
 */
@Composable
fun ZenSheetBackNavigation(
    inputFocusStates: List<MutableState<Boolean>>,
    dismissEnabled: Boolean = true,
    focusManager: FocusManager = LocalFocusManager.current,
    onDismissBack: () -> Unit,
) {
    ZenSheetImeBackHandler(
        inputFocusStates = inputFocusStates,
        focusManager = focusManager,
    )
    ZenSheetDismissBackHandler(
        enabled = dismissEnabled,
        onBack = onDismissBack,
    )
}

/**
 * Sürükleyerek kapatma / state geçişlerinde IME veya odak varken sheet gizlenmesini engeller.
 */
@Composable
fun rememberZenSheetHideInterceptor(
    inputFocusStates: List<MutableState<Boolean>>,
    focusManager: FocusManager = LocalFocusManager.current,
    shouldBlockDirtyHide: () -> Boolean = { false },
    onDirtyHideRequested: () -> Unit = {},
): (SheetValue) -> Boolean {
    val imeVisible = WindowInsets.isImeVisible
    val imeRef = rememberUpdatedState(imeVisible)
    val focusStatesRef = rememberUpdatedState(inputFocusStates)
    val focusManagerRef = rememberUpdatedState(focusManager)
    val dirtyRef = rememberUpdatedState(shouldBlockDirtyHide)
    val onDirtyRef = rememberUpdatedState(onDirtyHideRequested)

    return remember {
        { newValue ->
            when {
                newValue != SheetValue.Hidden -> true
                shouldConsumeBackForIme(imeRef.value, focusStatesRef.value) -> {
                    focusManagerRef.value.clearFocus()
                    false
                }
                dirtyRef.value() -> {
                    onDirtyRef.value()
                    false
                }
                else -> true
            }
        }
    }
}

/**
 * Scrim tıklamasında: klavye açıksa önce kapat, sheet'i hemen kapatma.
 */
@Composable
fun rememberZenSheetDismissOnScrim(
    onDismiss: () -> Unit,
    focusManager: FocusManager = LocalFocusManager.current,
): () -> Unit {
    val imeVisible = WindowInsets.isImeVisible
    val imeRef = rememberUpdatedState(imeVisible)
    val focusManagerRef = rememberUpdatedState(focusManager)
    val onDismissRef = rememberUpdatedState(onDismiss)

    return remember {
        {
            // Scrim: klavye açıkken yalnızca kapat; kapalıyken sheet'i kapat (odak kalabilir).
            if (imeRef.value) {
                focusManagerRef.value.clearFocus()
            } else {
                onDismissRef.value()
            }
        }
    }
}
