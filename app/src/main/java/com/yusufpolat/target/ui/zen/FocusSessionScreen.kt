package com.yusufpolat.target.ui.zen

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.yusufpolat.target.data.Task
import com.yusufpolat.target.ui.theme.ZenColors
import kotlinx.coroutines.delay

private val WORK_PRESETS = listOf(15, 20, 25, 30, 40, 45)
private val BREAK_PRESETS = listOf(3, 5, 7, 10, 15)

@Composable
fun FocusSessionScreen(
    task: Task,
    timeLeft: Int,
    isTimerRunning: Boolean,
    phase: FocusSessionPhase,
    showPomodoroCompleteCelebration: Boolean,
    workDurationSec: Int,
    breakDurationSec: Int,
    focusWorkMinutes: Int,
    focusBreakMinutes: Int,
    focusLongBreakMinutes: Int,
    focusSoundEnabled: Boolean,
    pomodorosToday: Int,
    onToggleTimer: () -> Unit,
    onReset: () -> Unit,
    onPrimaryComplete: () -> Unit,
    onDismissCelebration: () -> Unit,
    onDismissRequest: () -> Unit,
    onRequestDoNotDisturb: () -> Unit,
    onSetWorkMinutes: (Int) -> Unit,
    onSetBreakMinutes: (Int) -> Unit,
    onSetSoundEnabled: (Boolean) -> Unit,
) {
    val view = LocalView.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var policyRefresh by remember { mutableIntStateOf(0) }
    var showDurationSettings by rememberSaveable { mutableStateOf(false) }
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) policyRefresh++
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    val dndPolicyGranted = remember(policyRefresh) {
        FocusModeHelper.isNotificationPolicyAccessGranted(context)
    }

    val completedCountForBreak = remember(phase, pomodorosToday) {
        if (phase == FocusSessionPhase.BREAK && pomodorosToday % 4 == 3) {
            pomodorosToday + 1
        } else {
            pomodorosToday.coerceAtLeast(1)
        }
    }

    val sessionInCycle = remember(phase, pomodorosToday, completedCountForBreak) {
        FocusPomodoroPolicy.sessionInCycle(
            phase,
            if (phase == FocusSessionPhase.BREAK) completedCountForBreak else pomodorosToday,
        )
    }

    val activeBreakMinutes = remember(phase, pomodorosToday, focusBreakMinutes, focusLongBreakMinutes, completedCountForBreak) {
        FocusPomodoroPolicy.breakMinutesForPhase(
            phase,
            if (phase == FocusSessionPhase.BREAK) completedCountForBreak else pomodorosToday,
            focusBreakMinutes,
            focusLongBreakMinutes,
        )
    }

    val phaseStatusLabel = remember(phase, completedCountForBreak, pomodorosToday) {
        FocusPomodoroPolicy.phaseStatusLabel(
            phase,
            if (phase == FocusSessionPhase.BREAK) completedCountForBreak else pomodorosToday,
        )
    }

    val totalSec = when (phase) {
        FocusSessionPhase.WORK -> workDurationSec.coerceAtLeast(1)
        FocusSessionPhase.BREAK -> (activeBreakMinutes * 60).coerceAtLeast(1)
    }
    val progressPct = (1f - (timeLeft.toFloat() / totalSec)).coerceIn(0f, 1f) * 100f
    val ringColor = if (phase == FocusSessionPhase.WORK) ZenColors.AccentOrange else Color(0xFF34D399)
    val timeString = formatTimerMmSs(timeLeft)

    LaunchedEffect(showPomodoroCompleteCelebration) {
        if (showPomodoroCompleteCelebration) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            delay(3200)
            onDismissCelebration()
        }
    }

    val breakEnded = phase == FocusSessionPhase.BREAK && timeLeft <= 0 && !isTimerRunning
    val isWorkPhase = phase == FocusSessionPhase.WORK
    val contentOnDark = isWorkPhase

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isWorkPhase) Color(0xFF0F172A) else Color(0xFFF0FDF4)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            PomodoroFixedHeader(
                onClose = {
                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    onDismissRequest()
                },
                onDndClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    onRequestDoNotDisturb()
                },
                onToggleSettings = {
                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    showDurationSettings = !showDurationSettings
                },
                settingsExpanded = showDurationSettings,
                dndGranted = dndPolicyGranted,
                darkBackground = contentOnDark,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    task.text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (contentOnDark) Color.White.copy(alpha = 0.82f) else ZenColors.PrimaryDark,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    categorySectionPresentation(task.category).title,
                    fontSize = 12.sp,
                    color = if (contentOnDark) Color.White.copy(alpha = 0.5f) else ZenColors.TextGray,
                    modifier = Modifier.padding(top = 4.dp),
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    phaseStatusLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (contentOnDark) Color.White.copy(alpha = 0.65f) else ZenColors.TextGray,
                )

                Spacer(modifier = Modifier.height(24.dp))

                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(248.dp)) {
                    CircularProgressCanvas(
                        progress = progressPct,
                        color = ringColor,
                        trackColor = if (contentOnDark) Color.White.copy(alpha = 0.14f) else Color(0xFFE2E8F0),
                        strokeWidth = 12f,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Text(
                        timeString,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (contentOnDark) Color.White else ZenColors.PrimaryDark,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    "Seans $sessionInCycle / 4",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (contentOnDark) Color.White.copy(alpha = 0.55f) else ZenColors.TextGray,
                )

                Spacer(modifier = Modifier.height(28.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PomodoroSecondaryControl(
                        enabled = !showPomodoroCompleteCelebration && !breakEnded,
                        darkBackground = contentOnDark,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onReset()
                        },
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Sıfırla",
                            tint = controlIconTint(contentOnDark),
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(28.dp))

                    PomodoroPrimaryFab(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                            if (breakEnded) onPrimaryComplete() else onToggleTimer()
                        },
                        isWorkPhase = isWorkPhase,
                    ) {
                        Icon(
                            when {
                                breakEnded -> Icons.Rounded.SkipNext
                                isTimerRunning -> Icons.Rounded.Pause
                                else -> Icons.Rounded.PlayArrow
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(36.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(28.dp))

                    PomodoroSecondaryControl(
                        enabled = !showPomodoroCompleteCelebration,
                        darkBackground = contentOnDark,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                            onPrimaryComplete()
                        },
                    ) {
                        Icon(
                            Icons.Rounded.SkipNext,
                            contentDescription = if (isWorkPhase) "Atla" else "Molayı atla",
                            tint = controlIconTint(contentOnDark),
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            AnimatedVisibility(
                visible = showDurationSettings,
                enter = fadeIn(tween(200)) + expandVertically(tween(280)),
                exit = fadeOut(tween(160)) + shrinkVertically(tween(220)),
            ) {
                PomodoroDurationSettingsBar(
                    focusWorkMinutes = focusWorkMinutes,
                    focusBreakMinutes = focusBreakMinutes,
                    focusLongBreakMinutes = focusLongBreakMinutes,
                    focusSoundEnabled = focusSoundEnabled,
                    darkBackground = contentOnDark,
                    onWork = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onSetWorkMinutes(it)
                    },
                    onBreak = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onSetBreakMinutes(it)
                    },
                    onSound = onSetSoundEnabled,
                )
            }
        }

        if (showPomodoroCompleteCelebration) {
            val nextBreak = FocusPomodoroPolicy.breakMinutesForPhase(
                FocusSessionPhase.BREAK,
                (pomodorosToday + 1).coerceAtLeast(1),
                focusBreakMinutes,
                focusLongBreakMinutes,
            )
            PomodoroCompleteOverlay(
                workMinutesCompleted = focusWorkMinutes,
                nextBreakMinutes = nextBreak,
                onDismiss = onDismissCelebration,
            )
        }
    }
}

private fun formatTimerMmSs(timeLeftSec: Int): String {
    val m = timeLeftSec / 60
    val s = timeLeftSec % 60
    return "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
}

private fun controlIconTint(darkBackground: Boolean): Color =
    if (darkBackground) Color.White.copy(alpha = 0.88f) else ZenColors.PrimaryDark

@Composable
private fun PomodoroFixedHeader(
    onClose: () -> Unit,
    onDndClick: () -> Unit,
    onToggleSettings: () -> Unit,
    settingsExpanded: Boolean,
    dndGranted: Boolean,
    darkBackground: Boolean,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp),
        color = if (darkBackground) Color(0xFF0F172A) else Color.White,
        tonalElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Sarsılmaz Odak",
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = if (darkBackground) Color.White else ZenColors.PrimaryDark,
            )
            IconButton(onClick = onToggleSettings) {
                Icon(
                    Icons.Outlined.Tune,
                    contentDescription = if (settingsExpanded) "Süre ayarlarını gizle" else "Süreleri düzenle",
                    tint = when {
                        settingsExpanded -> ZenColors.AccentOrange
                        darkBackground -> Color.White.copy(alpha = 0.85f)
                        else -> ZenColors.PrimaryDark
                    },
                )
            }
            IconButton(onClick = onDndClick) {
                Icon(
                    Icons.Outlined.NotificationsOff,
                    contentDescription = if (dndGranted) "Rahatsız etme" else "Rahatsız etme izni",
                    tint = if (darkBackground) Color.White.copy(alpha = 0.85f) else ZenColors.PrimaryDark,
                )
            }
            IconButton(onClick = onClose) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = "Kapat",
                    tint = if (darkBackground) Color.White.copy(alpha = 0.85f) else ZenColors.PrimaryDark,
                )
            }
        }
    }
}

@Composable
private fun PomodoroSecondaryControl(
    enabled: Boolean,
    darkBackground: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(
                if (darkBackground) Color.White.copy(alpha = if (enabled) 0.12f else 0.06f)
                else Color.White.copy(alpha = if (enabled) 1f else 0.5f),
            )
            .border(
                1.dp,
                if (darkBackground) Color.White.copy(alpha = 0.2f) else ZenColors.StrokeSubtle,
                CircleShape,
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun PomodoroPrimaryFab(
    onClick: () -> Unit,
    isWorkPhase: Boolean,
    content: @Composable () -> Unit,
) {
    val bg = if (isWorkPhase) ZenColors.AccentOrange else Color(0xFF10B981)
    Box(
        modifier = Modifier
            .size(72.dp)
            .shadow(14.dp, CircleShape, spotColor = bg.copy(alpha = 0.45f))
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun PomodoroDurationSettingsBar(
    focusWorkMinutes: Int,
    focusBreakMinutes: Int,
    focusLongBreakMinutes: Int,
    focusSoundEnabled: Boolean,
    darkBackground: Boolean,
    onWork: (Int) -> Unit,
    onBreak: (Int) -> Unit,
    onSound: (Boolean) -> Unit,
) {
    val panelBg = if (darkBackground) Color(0xFF1E293B) else Color.White
    val labelColor = if (darkBackground) Color.White.copy(alpha = 0.85f) else ZenColors.PrimaryDark
    val mutedColor = if (darkBackground) Color.White.copy(alpha = 0.5f) else ZenColors.TextGray

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp)
            .background(panelBg)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        HorizontalDivider(
            color = if (darkBackground) Color.White.copy(alpha = 0.08f) else ZenColors.StrokeSubtle,
        )
        Spacer(modifier = Modifier.height(12.dp))

        DurationChipRow(
            label = "Odak",
            presets = WORK_PRESETS,
            selected = focusWorkMinutes,
            onSelect = onWork,
            selectedColor = ZenColors.AccentOrange,
            labelColor = labelColor,
            mutedColor = mutedColor,
            darkBackground = darkBackground,
        )
        Spacer(modifier = Modifier.height(10.dp))
        DurationChipRow(
            label = "Mola",
            presets = BREAK_PRESETS,
            selected = focusBreakMinutes,
            onSelect = onBreak,
            selectedColor = Color(0xFF10B981),
            labelColor = labelColor,
            mutedColor = mutedColor,
            darkBackground = darkBackground,
        )
        Text(
            "Her 4. odak sonrası uzun mola: $focusLongBreakMinutes dk (otomatik)",
            fontSize = 11.sp,
            color = mutedColor,
            modifier = Modifier.padding(top = 6.dp),
        )

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.AutoMirrored.Outlined.VolumeUp,
                    contentDescription = null,
                    tint = mutedColor,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Faz bitişinde ses",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = labelColor,
                )
            }
            Switch(
                checked = focusSoundEnabled,
                onCheckedChange = onSound,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = ZenColors.AccentOrange,
                ),
            )
        }
    }
}

@Composable
private fun DurationChipRow(
    label: String,
    presets: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit,
    selectedColor: Color,
    labelColor: Color,
    mutedColor: Color,
    darkBackground: Boolean,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = mutedColor,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            presets.forEach { min ->
                val isSelected = selected == min
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(min) },
                    label = {
                        Text(
                            "$min dk",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = selectedColor,
                        selectedLabelColor = Color.White,
                        containerColor = if (darkBackground) Color.White.copy(alpha = 0.08f) else Color(0xFFF8FAFC),
                        labelColor = labelColor,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = if (darkBackground) Color.White.copy(alpha = 0.15f) else ZenColors.StrokeSubtle,
                        selectedBorderColor = selectedColor,
                    ),
                )
            }
        }
    }
}
