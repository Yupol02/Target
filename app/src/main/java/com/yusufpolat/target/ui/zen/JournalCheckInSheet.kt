package com.yusufpolat.target.ui.zen

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yusufpolat.target.data.JournalMood
import com.yusufpolat.target.ui.theme.ZenColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalCheckInSheet(
    state: NoteFormState,
    onUpdate: (NoteFormState.() -> NoteFormState) -> Unit,
    onSave: () -> Unit,
    onRequestDismiss: (NoteFormState) -> Boolean,
    onConfirmDiscard: () -> Unit,
) {
    var showDiscardConfirm by rememberSaveable { mutableStateOf(false) }
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val noteFieldColors = rememberJournalNoteFieldColors()

    val sessionKey = remember(state.date, state.isEditing) {
        "${state.date}-${if (state.isEditing) "edit" else "new"}"
    }
    var localBody by rememberSaveable(sessionKey) { mutableStateOf(state.body) }
    LaunchedEffect(sessionKey) {
        localBody = state.body
    }

    fun workingState(): NoteFormState = state.copy(body = localBody)

    val isFormDirty = remember(state, localBody) {
        workingState().isDirty
    }

    val tryDismiss: () -> Unit = {
        if (onRequestDismiss(workingState())) {
            // Temiz form — ViewModel zaten kapattı.
        } else {
            showDiscardConfirm = true
        }
    }

    val isFormDirtyState = rememberUpdatedState(isFormDirty)
    val tryDismissState = rememberUpdatedState(tryDismiss)
    val noteInputFocused = rememberZenSheetInputFocus()
    val inputFocusStates = remember { listOf(noteInputFocused) }

    val hideInterceptor = rememberZenSheetHideInterceptor(
        inputFocusStates = inputFocusStates,
        focusManager = focusManager,
        shouldBlockDirtyHide = { isFormDirtyState.value },
        onDirtyHideRequested = { showDiscardConfirm = true },
    )

    val onScrimDismiss = rememberZenSheetDismissOnScrim(
        onDismiss = tryDismiss,
        focusManager = focusManager,
    )

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = hideInterceptor,
    )

    ModalBottomSheet(
        onDismissRequest = onScrimDismiss,
        sheetState = sheetState,
        properties = ZenModalFormSheetProperties,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(ZenColors.StrokeSubtle),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 24.dp)
                .navigationBarsPadding(),
        ) {
            Text(
                if (state.isEditing) "Bugünkü yansımayı güncelle" else "Hızlı check-in",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = ZenColors.PrimaryDark,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Duygu, enerji ve kısa bir not — kayıt anında zaman çizelgesine düşer.",
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = ZenColors.TextBodyMuted,
            )
            Spacer(modifier = Modifier.height(18.dp))

            Text(
                "Duygu",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = ZenColors.PrimaryDark,
            )
            Spacer(modifier = Modifier.height(8.dp))
            JournalSheetMoodRow(
                selected = state.mood,
                onSelect = { m ->
                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    onUpdate { copy(mood = m) }
                },
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Enerji",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ZenColors.PrimaryDark,
                )
                Text(
                    "${state.energy.coerceIn(1, 5)} / 5 · ${energyLevelTitle(state.energy)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = energyStepAccent(state.energy),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            JournalSheetEnergyRow(
                energy = state.energy,
                onEnergyChange = { next ->
                    onUpdate { copy(energy = next) }
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                },
            )

            Spacer(modifier = Modifier.height(16.dp))

            JournalNoteTextField(
                body = localBody,
                onBodyChange = { v ->
                    if (v.length <= NOTE_BODY_MAX_CHARS) {
                        localBody = v
                    }
                },
                colors = noteFieldColors,
                inputFocused = noteInputFocused,
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                    onUpdate { copy(body = localBody) }
                    onSave()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ZenColors.PrimaryDark,
                    contentColor = Color.White,
                ),
            ) {
                Text(
                    if (state.isEditing) "Güncelle" else "Kaydet",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
        }

        ZenSheetBackNavigation(
            inputFocusStates = inputFocusStates,
            dismissEnabled = !showDiscardConfirm,
            focusManager = focusManager,
            onDismissBack = {
            if (isFormDirtyState.value) {
                showDiscardConfirm = true
            } else {
                tryDismissState.value()
            }
            },
        )
    }

    if (showDiscardConfirm) {
        NoteDiscardDialog(
            onSaveAndExit = {
                showDiscardConfirm = false
                onUpdate { copy(body = localBody) }
                onSave()
            },
            onDiscard = {
                showDiscardConfirm = false
                onConfirmDiscard()
            },
            onCancel = { showDiscardConfirm = false },
        )
    }
}

@Composable
private fun rememberJournalNoteFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = ZenColors.PrimaryDark,
    unfocusedTextColor = ZenColors.PrimaryDark,
    focusedBorderColor = ZenColors.PrimaryDark.copy(alpha = 0.5f),
    unfocusedBorderColor = ZenColors.StrokeSubtle,
    focusedContainerColor = ZenColors.SurfaceCard,
    unfocusedContainerColor = ZenColors.SurfaceCard,
)

@Composable
private fun JournalNoteTextField(
    body: String,
    onBodyChange: (String) -> Unit,
    colors: TextFieldColors,
    inputFocused: MutableState<Boolean>,
) {
    OutlinedTextField(
        value = body,
        onValueChange = onBodyChange,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp)
            .onFocusChanged { inputFocused.value = it.isFocused },
        minLines = 4,
        maxLines = 8,
        label = { Text("Not") },
        placeholder = {
            Text(
                "Bugün zihninde neler var?",
                color = ZenColors.TextBodyMuted,
            )
        },
        supportingText = {
            Text(
                "${body.length} / $NOTE_BODY_MAX_CHARS",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
                fontSize = 11.sp,
                color = ZenColors.TextBodyMuted,
            )
        },
        shape = RoundedCornerShape(16.dp),
        colors = colors,
    )

}

@Composable
private fun NoteDiscardDialog(
    onSaveAndExit: () -> Unit,
    onDiscard: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Notu kaydet?") },
        text = { Text("Kaydedilmemiş değişikliklerin var.") },
        confirmButton = {
            TextButton(onClick = onSaveAndExit) {
                Text("Kaydet", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onDiscard) {
                    Text("Vazgeç", color = Color(0xFFDC2626), fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = onCancel) {
                    Text("İptal")
                }
            }
        },
    )
}

@Composable
private fun JournalSheetMoodRow(
    selected: JournalMood,
    onSelect: (JournalMood) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        JournalMood.entries.forEach { m ->
            val isSelected = selected == m
            val scale by animateFloatAsState(
                targetValue = if (isSelected) 1.06f else 1f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 400f),
                label = "sheet-mood-${m.ordinal}",
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(0.85f)
                    .scale(scale)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isSelected) m.chipBg else ZenColors.SurfaceMuted)
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) m.accent else ZenColors.StrokeSubtle,
                        shape = RoundedCornerShape(14.dp),
                    )
                    .clickable { onSelect(m) }
                    .padding(vertical = 8.dp),
            ) {
                Icon(
                    m.icon,
                    contentDescription = m.label,
                    tint = m.accent,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    m.shortLabel,
                    fontSize = 9.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) m.accent else ZenColors.TextBodyMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun JournalSheetEnergyRow(
    energy: Int,
    onEnergyChange: (Int) -> Unit,
) {
    val safe = energy.coerceIn(1, 5)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (level in 1..5) {
            val selected = safe == level
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) energyStepAccent(level).copy(alpha = 0.2f)
                        else ZenColors.SurfaceMuted,
                    )
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) energyStepAccent(level) else ZenColors.StrokeSubtle,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable { onEnergyChange(level) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "$level",
                    fontSize = 15.sp,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (selected) energyStepAccent(level) else ZenColors.TextBodyMuted,
                )
            }
        }
    }
}

private fun energyStepAccent(level: Int): Color = when (level.coerceIn(1, 5)) {
    1 -> Color(0xFFEF4444)
    2 -> Color(0xFFF97316)
    3 -> Color(0xFFF59E0B)
    4 -> Color(0xFF22C55E)
    else -> Color(0xFF059669)
}

private fun energyLevelTitle(level: Int): String = when (level.coerceIn(1, 5)) {
    1 -> "Çok düşük"
    2 -> "Düşük"
    3 -> "Orta"
    4 -> "Yüksek"
    else -> "Çok yüksek"
}
