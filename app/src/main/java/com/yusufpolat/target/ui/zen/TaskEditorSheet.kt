package com.yusufpolat.target.ui.zen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yusufpolat.target.data.Task
import com.yusufpolat.target.domain.TaskWeightPalette
import com.yusufpolat.target.ui.theme.ZenColors

private const val TASK_TEXT_MAX_LENGTH = 100
private const val EXIT_DOUBLE_BACK_WINDOW_MS = 2_000L

@Composable
private fun rememberEditorFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color(0xFF1F2937),
    unfocusedTextColor = Color(0xFF374151),
    focusedLabelColor = Color(0xFF374151),
    unfocusedLabelColor = Color(0xFF6B7280),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    state: TaskEditorState,
    availableCategories: List<String>,
    onUpdate: (TaskEditorState.() -> TaskEditorState) -> Unit,
    onSave: () -> Unit,
    onDelete: (Task) -> Unit,
    onRequestDismiss: (TaskEditorState) -> Boolean,
    onConfirmDiscard: () -> Unit,
) {
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showExitConfirm by rememberSaveable { mutableStateOf(false) }
    var lastExitBackPressMs by rememberSaveable { mutableLongStateOf(0L) }
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val fieldColors = rememberEditorFieldColors()

    // Metin alanları ViewModel'e her tuşta yazılmaz — üst ekran recompose olmaz, odak korunur.
    val sessionKey = remember(state.original?.entityId, state.isEditing) {
        if (state.isEditing) "edit-${state.original?.entityId}" else "new"
    }
    var localText by rememberSaveable(sessionKey) { mutableStateOf(state.text) }
    var localCategory by rememberSaveable(sessionKey) { mutableStateOf(state.category) }
    LaunchedEffect(sessionKey) {
        localText = state.text
        localCategory = state.category
    }

    fun workingState(): TaskEditorState = state.copy(text = localText, category = localCategory)

    val isFormDirty = remember(state, localText, localCategory) {
        workingState().isDirty
    }

    val tryDismiss: () -> Unit = {
        if (onRequestDismiss(workingState())) {
            // Temiz form — ViewModel zaten kapattı.
        } else {
            showExitConfirm = true
        }
    }

    val confirmExit: () -> Unit = {
        showExitConfirm = false
        lastExitBackPressMs = 0L
        onConfirmDiscard()
    }

    val tryDismissState = rememberUpdatedState(tryDismiss)
    val confirmExitState = rememberUpdatedState(confirmExit)
    val isFormDirtyState = rememberUpdatedState(isFormDirty)
    val taskInputFocused = rememberZenSheetInputFocus()
    val categoryInputFocused = rememberZenSheetInputFocus()
    val inputFocusStates = remember { listOf(taskInputFocused, categoryInputFocused) }

    val hideInterceptor = rememberZenSheetHideInterceptor(
        inputFocusStates = inputFocusStates,
        focusManager = focusManager,
        shouldBlockDirtyHide = { isFormDirtyState.value },
        onDirtyHideRequested = { showExitConfirm = true },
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
                .heightIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 24.dp)
                .navigationBarsPadding(),
        ) {
            AnimatedContent(
                targetState = state.isEditing,
                transitionSpec = {
                    (fadeIn() + expandVertically()) togetherWith (fadeOut() + shrinkVertically())
                },
                label = "editor-mode",
            ) { editing ->
                Text(
                    if (editing) "Görevi Düzenle" else "Yeni Görev",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ZenColors.PrimaryDark,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Ağırlık 0.01–1.0 arasında günlük ilerlemeye etkiyi belirler.",
                fontSize = 12.sp,
                color = ZenColors.TextGray,
            )
            Spacer(Modifier.height(20.dp))

            OutlinedTextField(
                value = localText,
                onValueChange = { v ->
                    if (v.length <= TASK_TEXT_MAX_LENGTH) {
                        localText = v
                    }
                },
                label = { Text("Görev metni") },
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { taskInputFocused.value = it.isFocused },
                singleLine = true,
                maxLines = 1,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    autoCorrectEnabled = true,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() },
                ),
            )
            Text(
                text = "${localText.length}/$TASK_TEXT_MAX_LENGTH",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, end = 4.dp),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = if (localText.length >= TASK_TEXT_MAX_LENGTH) {
                    Color(0xFFDC2626)
                } else {
                    ZenColors.TextGray
                },
                textAlign = TextAlign.End,
            )
            Spacer(Modifier.height(8.dp))

            Text("Kategori", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ZenColors.PrimaryDark)
            Spacer(Modifier.height(8.dp))
            CategoryChipsRow(
                categories = availableCategories,
                selected = localCategory,
                onSelect = { c -> localCategory = c },
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = localCategory,
                onValueChange = { localCategory = it },
                label = { Text("veya özel kategori") },
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { categoryInputFocused.value = it.isFocused },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
            )
            Spacer(Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TaskTimePickerChip(
                    time = state.time,
                    onClick = {
                        val activity = context.findFragmentActivity() ?: return@TaskTimePickerChip
                        val (hour, minute) = parseTaskEditorTimeForPicker(state.time)
                        showMaterialTimePicker(
                            activity = activity,
                            initialHour = hour,
                            initialMinute = minute,
                        ) { selectedHour, selectedMinute ->
                            onUpdate { copy(time = formatTaskEditorTime(selectedHour, selectedMinute)) }
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                TaskDatePickerCard(
                    date = state.date,
                    onClick = {
                        val activity = context.findFragmentActivity() ?: return@TaskDatePickerCard
                        showMaterialDatePicker(
                            activity = activity,
                            currentDate = state.date,
                        ) { picked ->
                            onUpdate { copy(date = picked) }
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(20.dp))

            Text("Ağırlık (etki)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ZenColors.PrimaryDark)
            Spacer(Modifier.height(8.dp))
            WeightChipsRow(
                weight = state.weight,
                onSelect = { w -> onUpdate { copy(weight = w) } },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Seçili: ${TaskWeightPalette.labelFor(state.weight)} · ${"%.2f".format(state.weight)}",
                fontSize = 12.sp,
                color = ZenColors.TextGray,
            )
            Spacer(Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AnimatedVisibility(visible = state.isEditing) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFEE2E2)),
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Sil",
                            tint = Color(0xFFDC2626),
                        )
                    }
                }
                TextButton(
                    onClick = tryDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                ) {
                    Text("İptal", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        onUpdate { copy(text = localText, category = localCategory) }
                        onSave()
                    },
                    modifier = Modifier
                        .weight(1.6f)
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ZenColors.PrimaryDark,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(
                        if (state.isEditing) "Kaydet" else "Ekle",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                    )
                }
            }
        }

        ZenSheetBackNavigation(
            inputFocusStates = inputFocusStates,
            dismissEnabled = !showDeleteConfirm,
            focusManager = focusManager,
            onDismissBack = {
            when {
                showExitConfirm -> confirmExitState.value()
                else -> {
                    val now = System.currentTimeMillis()
                    if (now - lastExitBackPressMs < EXIT_DOUBLE_BACK_WINDOW_MS) {
                        confirmExitState.value()
                    } else {
                        lastExitBackPressMs = now
                        showExitConfirm = true
                    }
                }
            }
            },
        )
    }

    if (showDeleteConfirm && state.original != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Görevi sil") },
            text = { Text("Bu görevi silmek istediğinizden emin misiniz? Geri alınamaz.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(state.original)
                }) {
                    Text("Sil", color = Color(0xFFDC2626), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Vazgeç") }
            },
        )
    }

    if (showExitConfirm) {
        EditorExitDialog(
            isDirty = isFormDirty,
            onConfirmExit = confirmExit,
            onCancel = {
                showExitConfirm = false
                lastExitBackPressMs = 0L
            },
        )
    }
}

@Composable
private fun TaskDatePickerCard(
    date: java.time.LocalDate?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val display = taskEditorDateDisplay(date)
    val hasSelection = date != null
    Card(
        onClick = onClick,
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFF9CA3AF)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                Icons.Outlined.CalendarMonth,
                contentDescription = "Tarih seç",
                tint = Color(0xFF374151),
                modifier = Modifier.size(18.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                Text(
                    "Tarih",
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF6B7280),
                )
                Text(
                    display,
                    fontSize = 13.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (hasSelection) Color(0xFF374151) else Color(0xFF9CA3AF),
                )
            }
        }
    }
}

@Composable
private fun TaskTimePickerChip(
    time: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val display = taskEditorTimeDisplay(time)
    Box(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, Color(0xFF9CA3AF), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                Icons.Outlined.Schedule,
                contentDescription = "Saat seç",
                tint = Color(0xFF374151),
                modifier = Modifier.size(18.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                Text(
                    "Saat",
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF6B7280),
                )
                Text(
                    display,
                    fontSize = 13.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (time.isNullOrBlank()) Color(0xFF9CA3AF) else Color(0xFF374151),
                )
            }
        }
    }
}

@Composable
private fun EditorExitDialog(
    isDirty: Boolean,
    onConfirmExit: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Çıkış yapmak istiyor musunuz?") },
        text = {
            Text(
                if (isDirty) {
                    "Kaydedilmemiş değişiklikleriniz kaybolacak."
                } else {
                    "Görev ekleme ekranından çıkılacak."
                },
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirmExit) {
                Text("Çık", color = Color(0xFFDC2626), fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text("Vazgeç") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryChipsRow(
    categories: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        categories.forEach { c ->
            FilterChip(
                selected = c == selected,
                onClick = { onSelect(c) },
                label = { Text(c, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ZenColors.PrimaryDark,
                    selectedLabelColor = Color.White,
                ),
            )
        }
    }
}

@Composable
private fun WeightChipsRow(
    weight: Float,
    onSelect: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TaskWeightPalette.all.forEach { (label, w) ->
            WeightChip(
                label = label,
                weight = w,
                selected = kotlin.math.abs(weight - w) < 0.005f,
                onClick = { onSelect(w) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun WeightChip(
    label: String,
    weight: Float,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) ZenColors.AccentOrange else Color.White,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "weight-chip",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) Color.White else ZenColors.TextGray,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "weight-chip-text",
    )
    Box(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .border(
                1.dp,
                if (selected) ZenColors.AccentOrange else ZenColors.StrokeSubtle,
                RoundedCornerShape(14.dp),
            )
            .clickable { onClick() }
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = labelColor)
            Text("${(weight * 100).toInt()}%", fontSize = 10.sp, color = labelColor)
        }
    }
}
