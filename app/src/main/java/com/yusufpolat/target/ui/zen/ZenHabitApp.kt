package com.yusufpolat.target.ui.zen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddTask
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yusufpolat.target.data.applyLiveBadgeState
import com.yusufpolat.target.data.imports.SpreadsheetDocumentReader
import com.yusufpolat.target.data.defaultZenBadges
import com.yusufpolat.target.data.ZenProgression
import com.yusufpolat.target.data.ZenStreak
import com.yusufpolat.target.domain.WeightedProgressCalculator
import com.yusufpolat.target.ui.gamification.GamificationShowcaseScreen
import com.yusufpolat.target.ui.theme.ZenColors
import com.yusufpolat.target.ui.zen.analytics.AdvancedAnalyticsScreen
import com.yusufpolat.target.ui.zen.focusplan.ModernDateSelector
import com.yusufpolat.target.ui.zen.focusplan.datePillKeyToLocalDate
import com.yusufpolat.target.ui.zen.focusplan.toDatePillUiModels
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate

private val DefaultAvailableCategories = listOf(
    "Sabah Rutini",
    "Sabah Odak",
    "Öğle Uygulama",
    "Akşam Üstü",
    "Fiziksel Disiplin",
    "Mental Temizlik",
    "Kültürel Kapanış",
    "Genel",
)

@Composable
fun ZenHabitApp(
    viewModel: ZenHabitViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.restoreFocusNotificationPolicy()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.userMessage?.id) {
        val message = uiState.userMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = message.text,
            withDismissAction = true,
        )
        viewModel.clearUserMessage()
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { ev ->
            when (ev) {
                is ZenEvent.Toast -> snackbarHostState.showSnackbar(ev.message)
                is ZenEvent.ImportLoading,
                is ZenEvent.ImportSucceeded,
                is ZenEvent.ImportFailed,
                -> Unit // İçe aktarma bildirimleri userMessage üzerinden (kayıpsız)
            }
        }
    }

    // Tüm filtreleme artık `dayDate` üzerinden — eski `scheduleDayIndex` bug'ı
    // (program penceresi dışındaki tarihler için -1 dönmesi) ortadan kalktı.
    val currentDayTasks = uiState.tasks.filter { it.dayDate == uiState.selectedDate }
    val dayProgress = remember(currentDayTasks) { WeightedProgressCalculator.forDay(currentDayTasks) }
    val levelProgress = ZenProgression.levelProgress(uiState.xp)
    val level = levelProgress.level
    val levelTitle = ZenProgression.rankTitle(level)
    val xpProgress = levelProgress.ringProgress * 100f
    val streakDisplay = ZenStreak.streakForDisplay(
        LocalDate.now(),
        uiState.lastStreakActivityDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        uiState.streakCount,
    )

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val bytes = SpreadsheetDocumentReader.readBytes(context, uri)
            viewModel.importSpreadsheet(bytes)
        } catch (e: Exception) {
            viewModel.notifyImportError(e.message ?: "Dosya okunamadı")
        }
    }

    Scaffold(
        containerColor = ZenColors.BgColor,
        bottomBar = {
            BottomNavBar(uiState.activeTab) { viewModel.onBottomNavSelect(it) }
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                val isSuccess = data.visuals.message.startsWith("Plan başarıyla aktarıldı")
                val isFailure = data.visuals.message.startsWith("Veri aktarılamadı")
                Snackbar(
                    snackbarData = data,
                    containerColor = when {
                        isSuccess -> Color(0xFF166534)
                        isFailure -> Color(0xFF991B1B)
                        else -> ZenColors.PrimaryDark
                    },
                    contentColor = Color.White,
                    actionColor = Color.White.copy(alpha = 0.9f),
                )
            }
        },
        floatingActionButton = {
            AnimatedVisibility(visible = uiState.activeTab == "plan") {
                PlanToolbarFab(
                    onCreate = { viewModel.openCreateEditor() },
                    onImportCsv = {
                        csvLauncher.launch(
                            arrayOf(
                                "text/csv",
                                "text/comma-separated-values",
                                "text/plain",
                                "application/vnd.ms-excel",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "application/octet-stream",
                                "*/*",
                            ),
                        )
                    },
                    onDeleteImported = { viewModel.deleteImportedTasks() },
                )
            }
        },
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
            ) {
                val flameActive = remember(currentDayTasks) {
                    isStreakFlameActive(currentDayTasks)
                }
                val flameRatio = remember(currentDayTasks) {
                    dailyCompletionRatio(currentDayTasks)
                }
                GlobalHeader(
                    activeTab = uiState.activeTab,
                    level = level,
                    levelTitle = levelTitle,
                    xpProgress = xpProgress,
                    showXpAnim = uiState.showGlobalXpAnim,
                    streak = streakDisplay,
                    pomodorosToday = uiState.pomodorosToday,
                    streakFlameActive = flameActive,
                    streakCompletionRatio = flameRatio,
                )

                AnimatedVisibility(visible = uiState.activeTab == "plan") {
                    ModernDateSelector(
                        dates = viewModel.timeline.toDatePillUiModels(uiState.selectedDate),
                        onDateClick = { key -> viewModel.selectDate(datePillKeyToLocalDate(key)) },
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                ) {
                    AnimatedContent(
                        targetState = uiState.activeTab,
                        transitionSpec = {
                            (fadeIn() + slideInVertically { it / 8 }) togetherWith
                                (fadeOut() + slideOutVertically { -it / 8 })
                        },
                        label = "zen-tab",
                    ) { tab ->
                        when (tab) {
                            "plan" -> if (uiState.tasks.isEmpty()) {
                                TasksEmptyState(
                                    onCreateTask = { viewModel.openCreateEditor() },
                                    onImportCsv = {
                                        csvLauncher.launch(
                                            arrayOf(
                                                "text/csv",
                                                "text/comma-separated-values",
                                                "text/plain",
                                                "application/vnd.ms-excel",
                                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                                "application/octet-stream",
                                                "*/*",
                                            ),
                                        )
                                    },
                                )
                            } else {
                                PlanScreen(
                                    tasks = currentDayTasks,
                                    progress = dayProgress.percent,
                                    pomodorosToday = uiState.pomodorosToday,
                                    onTaskToggle = viewModel::onTaskToggle,
                                    onFocusStart = viewModel::onFocusStart,
                                    onEditTask = viewModel::openEditEditor,
                                    onDeleteTask = viewModel::deleteTask,
                                )
                            }

                            "analiz" -> AdvancedAnalyticsScreen(
                                tasks = uiState.tasks,
                                selectedDate = uiState.selectedDate,
                                pomodoroLast7Days = uiState.pomodoroLast7Days,
                                pomodoroLast7Minutes = uiState.pomodoroLast7Minutes,
                                focusWorkMinutes = uiState.focusWorkMinutes,
                                onCreateTask = { viewModel.openCreateEditor() },
                                viewModel = viewModel,
                            )
                            "gunluk" -> JournalScreen(
                                entries = uiState.journalEntries,
                                onDelete = viewModel::deleteJournalEntry,
                            )
                            "rozetler" -> {
                                val unlockedRatio = remember(uiState.tieredAchievements) {
                                    val total = uiState.tieredAchievements.size.coerceAtLeast(1)
                                    val unlocked = uiState.tieredAchievements.count { it.isUnlocked }
                                    ((unlocked * 100f) / total).roundToInt()
                                }
                                GamificationShowcaseScreen(
                                    totalXp = uiState.xp,
                                    level = level,
                                    levelTitle = levelTitle,
                                    collectionPercent = unlockedRatio,
                                    achievements = uiState.tieredAchievements,
                                    pendingCelebrationKeys = uiState.tieredCelebrationKeys,
                                    onConsumeCelebration = viewModel::consumeTieredCelebration,
                                )
                            }
                            else -> Box(Modifier.fillMaxSize())
                        }
                    }
                }
            }

            if (uiState.importUiState is ImportUiState.Loading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = ZenColors.AccentOrange)
                }
            }

            uiState.epicCelebration?.let { ev ->
                EpicCelebrationOverlay(
                    data = ev.toOverlayData(),
                    onDismiss = viewModel::dismissEpicCelebration,
                )
            }

            uiState.taskEditor?.let { editor ->
                TaskEditorSheet(
                    state = editor,
                    availableCategories = DefaultAvailableCategories,
                    onUpdate = viewModel::updateEditor,
                    onSave = viewModel::saveEditor,
                    onDelete = viewModel::deleteTask,
                    onRequestDismiss = viewModel::requestDismissEditor,
                    onConfirmDiscard = viewModel::confirmDiscardEditor,
                )
            }

            if (uiState.focusTask != null) {
                Dialog(
                    onDismissRequest = viewModel::onDismissFocusSheet,
                    properties = DialogProperties(
                        usePlatformDefaultWidth = false,
                        decorFitsSystemWindows = false,
                    ),
                ) {
                    Box(Modifier.fillMaxSize()) {
                        FocusSessionScreen(
                            task = uiState.focusTask!!,
                            timeLeft = uiState.timeLeft,
                            isTimerRunning = uiState.isTimerRunning,
                            phase = uiState.focusSessionPhase,
                            showPomodoroCompleteCelebration = uiState.showPomodoroCompleteCelebration,
                            workDurationSec = uiState.focusWorkMinutes * 60,
                            breakDurationSec = uiState.focusBreakMinutes * 60,
                            focusWorkMinutes = uiState.focusWorkMinutes,
                            focusBreakMinutes = uiState.focusBreakMinutes,
                            focusLongBreakMinutes = uiState.focusLongBreakMinutes,
                            focusSoundEnabled = uiState.focusSoundEnabled,
                            pomodorosToday = uiState.pomodorosToday,
                            onToggleTimer = viewModel::onTimerToggle,
                            onReset = viewModel::onTimerReset,
                            onPrimaryComplete = viewModel::onTimerComplete,
                            onDismissCelebration = viewModel::dismissPomodoroCelebration,
                            onDismissRequest = viewModel::onDismissFocusSheet,
                            onRequestDoNotDisturb = {
                                if (FocusModeHelper.isNotificationPolicyAccessGranted(context)) {
                                    FocusModeHelper.tryEnableDoNotDisturb(context)
                                } else {
                                    FocusModeHelper.openNotificationPolicySettings(context)
                                }
                            },
                            onSetWorkMinutes = viewModel::setFocusWorkMinutes,
                            onSetBreakMinutes = viewModel::setFocusBreakMinutes,
                            onSetSoundEnabled = viewModel::setFocusSoundEnabled,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Plan ekranındaki tek "+" FAB'i. Tıklayınca ModalBottomSheet açılır ve
 * üç eylem sunar: Yeni Görev, E-tablo (CSV/Excel), içe aktarılanları sil.
 * geçtiği için tek FAB + sheet pattern'ine geçildi (Material 3 önerisi).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlanToolbarFab(
    onCreate: () -> Unit,
    onImportCsv: () -> Unit,
    onDeleteImported: () -> Unit,
) {
    var showSheet by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ExtendedFloatingActionButton(
        onClick = { showSheet = true },
        containerColor = ZenColors.PrimaryDark,
        contentColor = Color.White,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
        elevation = androidx.compose.material3.FloatingActionButtonDefaults.elevation(
            defaultElevation = 6.dp,
        ),
    ) {
        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(20.dp))
        Text(
            text = "  Görev Ekle",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
        )
    }

    if (showSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(
                topStart = 28.dp,
                topEnd = 28.dp,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 8.dp, bottom = 24.dp)
                    .navigationBarsPadding(),
            ) {
                Text(
                    "Görev Ekle",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = ZenColors.PrimaryDark,
                )
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                    "Tek tek ekle veya CSV / Excel dosyasından planını içe aktar.",
                    fontSize = 12.sp,
                    color = ZenColors.TextGray,
                )
                Spacer(modifier = Modifier.size(20.dp))

                ActionTile(
                    icon = Icons.Outlined.AddTask,
                    title = "Yeni Görev",
                    subtitle = "Elle tek görev oluştur",
                    tint = ZenColors.PrimaryDark,
                    bg = Color(0xFFEFF6FF),
                    onClick = {
                        showSheet = false
                        onCreate()
                    },
                )
                Spacer(modifier = Modifier.size(10.dp))
                ActionTile(
                    icon = Icons.Outlined.TableChart,
                    title = "E-Tablo (CSV) Seç",
                    subtitle = "CSV, Excel (.xlsx) veya Sheets dışa aktarımı",
                    tint = Color(0xFF059669),
                    bg = Color(0xFFD1FAE5),
                    onClick = {
                        showSheet = false
                        onImportCsv()
                    },
                )
                Spacer(modifier = Modifier.size(16.dp))
                ActionTile(
                    icon = Icons.Outlined.DeleteSweep,
                    title = "İçe aktarılanları sil",
                    subtitle = "CSV / Excel ile eklenen tüm görevler",
                    tint = Color(0xFFB91C1C),
                    bg = Color(0xFFFEE2E2),
                    onClick = {
                        showSheet = false
                        showDeleteConfirm = true
                    },
                )
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("İçe aktarılan görevler silinsin mi?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "CSV veya Excel ile eklenen görevler kalıcı olarak silinir. " +
                        "Elle eklediğiniz görevler etkilenmez.",
                    fontSize = 14.sp,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteImported()
                    },
                ) {
                    Text("Sil", color = Color(0xFFB91C1C), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Vazgeç")
                }
            },
        )
    }
}

@Composable
private fun ActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ZenColors.BgColor)
            .border(1.dp, ZenColors.StrokeSubtle, RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(bg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.size(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ZenColors.PrimaryDark)
            Spacer(modifier = Modifier.size(2.dp))
            Text(subtitle, fontSize = 11.sp, color = ZenColors.TextGray)
        }
    }
}
