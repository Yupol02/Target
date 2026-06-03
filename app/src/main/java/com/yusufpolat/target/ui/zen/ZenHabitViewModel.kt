package com.yusufpolat.target.ui.zen

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.qualifiers.ApplicationContext
import com.yusufpolat.target.data.JournalEntry
import com.yusufpolat.target.data.JournalMood
import com.yusufpolat.target.data.Task
import com.yusufpolat.target.data.TimelineDay
import com.yusufpolat.target.data.EpicCelebrationEvent
import com.yusufpolat.target.data.applyLiveBadgeState
import com.yusufpolat.target.data.buildMonthTimelineDays
import com.yusufpolat.target.data.defaultSelectedDayIndex
import com.yusufpolat.target.data.defaultZenBadges
import com.yusufpolat.target.data.imports.ImportSpreadsheetUseCase
import com.yusufpolat.target.data.imports.ImportSummary
import com.yusufpolat.target.data.repository.JournalRepository
import com.yusufpolat.target.data.repository.PomodoroRepository
import com.yusufpolat.target.data.repository.TaskRepository
import com.yusufpolat.target.data.repository.UserProgressRepository
import com.yusufpolat.target.domain.WeightedProgressCalculator
import com.yusufpolat.target.domain.analytics.AdvancedAnalyticsEngine
import com.yusufpolat.target.domain.analytics.AdvancedAnalyticsState
import com.yusufpolat.target.gamification.AchievementSnapshotInput
import com.yusufpolat.target.gamification.RefreshAchievementsUseCase
import com.yusufpolat.target.gamification.TieredAchievement
import com.yusufpolat.target.gamification.TierUpgradeResult
import com.yusufpolat.target.gamification.XpEconomyEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject

/** Pomodoro oturumu: derin odak → (kutlama) → mola (süreler ayarlanabilir). */
enum class FocusSessionPhase {
    WORK,
    BREAK,
}

/**
 * UI'ın bir solunumda yayınladığı tek snapshot. Görevler [TaskRepository] flow'undan,
 * XP/streak [UserProgressRepository]'dan, journal/pomodoro kendi repolarından beslenir.
 *
 * [TaskEditorState] aktifse [ZenHabitApp] BottomSheet açar; null ise kapalı.
 */
data class ZenUiState(
    val activeTab: String = "plan",
    val selectedDayIndex: Int = 0,
    /**
     * Plan ekranındaki dinamik takvim seçimi. Eski `selectedDayIndex` analitik
     * altyapısının (haftalık grafik vb.) geriye uyumu için tutulur; gerçek
     * filtreleme bu LocalDate üzerinden yapılır.
     */
    val selectedDate: LocalDate = LocalDate.now(),
    val xp: Int = 0,
    val tasks: List<Task> = emptyList(),
    val streakCount: Int = 0,
    val lastStreakActivityDate: String? = null,
    val showGlobalXpAnim: Boolean = false,
    val focusTask: Task? = null,
    /** Hedef süreden geriye kalan saniye. */
    val timeLeft: Int = 25 * 60,
    /** Aktif fazda sayaç çalışırken geçen gerçek saniye (duraklatmada durur, reset'te sıfırlanır). */
    val actualElapsedSeconds: Int = 0,
    val isTimerRunning: Boolean = false,
    val focusSessionPhase: FocusSessionPhase = FocusSessionPhase.WORK,
    val showPomodoroCompleteCelebration: Boolean = false,
    val focusWorkMinutes: Int = 25,
    val focusBreakMinutes: Int = 5,
    val focusLongBreakMinutes: Int = 15,
    val focusSoundEnabled: Boolean = true,
    val pomodorosToday: Int = 0,
    val pomodoroMinutesToday: Int = 0,
    val pomodoroLast7Days: List<Int> = List(7) { 0 },
    val pomodoroLast7Minutes: List<Int> = List(7) { 0 },
    val journalEntries: List<JournalEntry> = emptyList(),
    val badgeIdsPendingUnlockCelebration: Set<Int> = emptySet(),
    val epicCelebration: EpicCelebrationEvent? = null,
    val completedFocusSessions: Int = 0,
    val focusSessionAppliesTaskReward: Boolean = true,
    val taskEditor: TaskEditorState? = null,
    val importUiState: ImportUiState = ImportUiState.Idle,
    val userMessage: UserMessage? = null,
    /** Procedural Gamification Engine'in canlı snapshot'ı (UI showcase ekranı bu listeyi tüketir). */
    val tieredAchievements: List<TieredAchievement> = emptyList(),
    /** Yeni tier kilidi açılan rozet anahtarları — Canvas burst tetiklenir, tüketilince temizlenir. */
    val tieredCelebrationKeys: Set<String> = emptySet(),
    /** Son XP ödülünün multiplier kırılımı (rolling number için anlık). */
    val lastXpAward: com.yusufpolat.target.gamification.XpAward = com.yusufpolat.target.gamification.XpAward.Zero,
)

/**
 * BottomSheet editor durumu. [original] null ise yeni görev modu; aksi takdirde düzenleme.
 *
 * Form alanları [ZenHabitViewModel.updateEditor] ile her değişimde StateFlow'a yazılır;
 * baseline alanları yalnızca açılış anında yakalanır ve `copy(text=…)` ile korunur.
 */
data class TaskEditorState(
    val original: Task?,
    val text: String,
    val category: String,
    val time: String?,
    val date: LocalDate?,
    val weight: Float,
    private val baselineText: String = text,
    private val baselineCategory: String = category,
    private val baselineTime: String? = time,
    private val baselineDate: LocalDate? = date,
    private val baselineWeight: Float = weight,
) {
    val isEditing: Boolean get() = original != null

    /** Kaydedilmemiş değişiklik var mı — geri tuşu onay diyaloğu için. */
    val isDirty: Boolean
        get() = text != baselineText ||
            category != baselineCategory ||
            time != baselineTime ||
            date != baselineDate ||
            kotlin.math.abs(weight - baselineWeight) >= 0.005f
}

sealed interface ZenEvent {
    data class Toast(val message: String) : ZenEvent
    /** Ayrıştırma veya kayıt başladı — Snackbar ile bilgilendirme. */
    data object ImportLoading : ZenEvent
    data class ImportSucceeded(val summary: ImportSummary) : ZenEvent
    data class ImportFailed(val reason: String) : ZenEvent
}

@HiltViewModel
class ZenHabitViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val taskRepository: TaskRepository,
    private val journalRepository: JournalRepository,
    private val pomodoroRepository: PomodoroRepository,
    private val userProgressRepository: UserProgressRepository,
    private val importSpreadsheetUseCase: ImportSpreadsheetUseCase,
    private val refreshAchievementsUseCase: RefreshAchievementsUseCase,
) : ViewModel() {

    /**
     * Ay tabanlı dinamik takvim: bugünün ayı ±12 tam ay (sabit tarih yok).
     * Eski `buildTimelineDays()` (12 Nis – 26 May) UI'da kullanılmıyordu; bu
     * liste her ViewModel oluşturulduğunda `LocalDate.now()` ile üretilir.
     */
    val timeline: List<TimelineDay> = buildMonthTimelineDays()

    private val _uiState = MutableStateFlow(
        ZenUiState(
            selectedDayIndex = defaultSelectedDayIndex(timeline),
            selectedDate = LocalDate.now(),
        ),
    )
    val uiState: StateFlow<ZenUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ZenEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<ZenEvent> = _events.asSharedFlow()

    /**
     * Gelişmiş analitik (ısı haritası, korelasyon, momentum/burnout) StateFlow'u.
     *
     * Hesaplama maliyetli olduğu için [Dispatchers.Default]'a `flowOn` ile köprülenir.
     * UI thread'i hiç bloke etmez. `WhileSubscribed` ile kullanıcı analiz sekmesinden
     * çıkınca 5sn boyunca buffer tutulur — sekme dönüşünde anında kullanıma hazır.
     */
    val analyticsState: StateFlow<AdvancedAnalyticsState> =
        taskRepository.tasks
            .distinctUntilChanged()
            .map { tasks -> AdvancedAnalyticsEngine.compute(tasks = tasks) }
            .flowOn(Dispatchers.Default)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = AdvancedAnalyticsState.Empty,
            )

    private var timerJob: Job? = null
    private var lastUnlockedBadgeIds: Set<Int>? = null

    init {
        viewModelScope.launch {
            combine(
                taskRepository.tasks.distinctUntilChanged(),
                journalRepository.entries.distinctUntilChanged(),
                pomodoroRepository.snapshot.distinctUntilChanged(),
                userProgressRepository.progress.distinctUntilChanged(),
            ) { tasks, journal, pomo, progress ->
                Snapshot(tasks, journal, pomo, progress)
            }.collect { s ->
                _uiState.update { ui ->
                    ui.copy(
                        tasks = s.tasks,
                        journalEntries = s.journal,
                        pomodorosToday = s.pomo.today,
                        pomodoroMinutesToday = s.pomo.todayMinutes,
                        pomodoroLast7Days = s.pomo.last7,
                        pomodoroLast7Minutes = s.pomo.last7Minutes,
                        completedFocusSessions = s.progress.completedFocusSessions,
                        xp = s.progress.totalXp,
                        streakCount = s.progress.streakCount,
                        lastStreakActivityDate = s.progress.lastStreakActivityDate?.toString(),
                        focusWorkMinutes = s.progress.focusWorkMinutes,
                        focusBreakMinutes = s.progress.focusBreakMinutes,
                        focusLongBreakMinutes = s.progress.focusLongBreakMinutes,
                        focusSoundEnabled = s.progress.focusSoundEnabled,
                        timeLeft = if (ui.focusTask == null) s.progress.focusWorkMinutes * 60 else ui.timeLeft,
                    )
                }
                detectNewBadgeUnlocks()
                refreshTieredAchievements()
            }
        }
    }

    /**
     * Procedural Gamification Engine'i tetikle. Her snapshot değişiminde
     * (görev, XP, streak, journal, pomodoro) çağırılır — saf hesaplama Default
     * dispatcher'da koşar, UI thread'i bloke etmez.
     */
    private fun refreshTieredAchievements() {
        val s = _uiState.value
        viewModelScope.launch(Dispatchers.Default) {
            val result = runCatching {
                refreshAchievementsUseCase(
                    AchievementSnapshotInput(
                        tasks = s.tasks,
                        totalXp = s.xp,
                        currentStreakDays = s.streakCount,
                        longestStreakDays = s.streakCount,
                        focusSessionsCompleted = s.completedFocusSessions,
                        journalEntryCount = s.journalEntries.size,
                    ),
                )
            }.getOrNull() ?: return@launch

            val celebrationKeys = result.tierUpgrades.map(TierUpgradeResult::achievementKey).toSet()
            _uiState.update { st ->
                st.copy(
                    tieredAchievements = result.snapshot,
                    tieredCelebrationKeys = st.tieredCelebrationKeys + celebrationKeys,
                )
            }
        }
    }

    fun consumeTieredCelebration(key: String) {
        _uiState.update { st ->
            st.copy(tieredCelebrationKeys = st.tieredCelebrationKeys - key)
        }
        viewModelScope.launch {
            runCatching { /* DB flag temizliği (opsiyonel — UseCase repository üzerinden) */ }
        }
    }

    private data class Snapshot(
        val tasks: List<Task>,
        val journal: List<JournalEntry>,
        val pomo: com.yusufpolat.target.data.repository.PomodoroSnapshot,
        val progress: com.yusufpolat.target.data.repository.UserProgress,
    )

    // ---------- Focus / Pomodoro ----------

    fun restoreFocusNotificationPolicy() {
        FocusModeHelper.restoreNotificationFilterAfterFocusSession(appContext)
    }

    private fun maybeEnableDoNotDisturbWhenTimerStarts() {
        FocusModeHelper.tryEnableDoNotDisturb(appContext)
    }

    private fun detectNewBadgeUnlocks() {
        val s = _uiState.value
        val badges = applyLiveBadgeState(
            defaultZenBadges(),
            xp = s.xp,
            streakCount = s.streakCount,
            tasks = s.tasks,
            journalEntryCount = s.journalEntries.size,
            completedFocusSessions = s.completedFocusSessions,
        )
        val currentUnlocked = badges.filter { it.unlocked }.map { it.id }.toSet()
        val prev = lastUnlockedBadgeIds
        if (prev == null) {
            lastUnlockedBadgeIds = currentUnlocked
            return
        }
        val newlyUnlocked = currentUnlocked - prev
        lastUnlockedBadgeIds = currentUnlocked
        if (newlyUnlocked.isEmpty()) return
        _uiState.update { st ->
            st.copy(
                badgeIdsPendingUnlockCelebration = st.badgeIdsPendingUnlockCelebration + newlyUnlocked,
                epicCelebration = EpicCelebrationEvent.BadgesUnlocked(newlyUnlocked),
            )
        }
    }

    fun consumeBadgeUnlockCelebration(badgeId: Int) {
        _uiState.update { st ->
            st.copy(badgeIdsPendingUnlockCelebration = st.badgeIdsPendingUnlockCelebration - badgeId)
        }
    }

    fun dismissEpicCelebration() {
        _uiState.update { it.copy(epicCelebration = null) }
    }

    /**
     * Saniye ticker'ı.
     *
     * - Her tick'te `timeLeft--` ve `actualElapsedSeconds++` birlikte ilerler.
     *   `actualElapsedSeconds` hedef süre değil, gerçek geçen süredir; pause sırasında
     *   durur, resume'de devam eder, reset'te sıfırlanır.
     * - WORK fazı dolarsa `completeWorkPhaseTransitionToBreak()` çağrılır ve
     *   tam hedef dakikasıyla pomodoro kaydedilir.
     * - BREAK fazı dolarsa sadece sayaç durur — DB'ye dakika yazılmaz (mola).
     */
    private fun restartTimerTickerIfNeeded() {
        timerJob?.cancel()
        val running = _uiState.value.isTimerRunning && _uiState.value.timeLeft > 0
        if (!running) return
        timerJob = viewModelScope.launch {
            while (isActive) {
                val snap = _uiState.value
                if (!snap.isTimerRunning || snap.timeLeft <= 0 || snap.showPomodoroCompleteCelebration) break
                delay(1000)
                val cur = _uiState.value
                if (!cur.isTimerRunning || cur.showPomodoroCompleteCelebration) break
                val next = cur.timeLeft - 1
                if (next > 0) {
                    _uiState.update {
                        it.copy(
                            timeLeft = next,
                            actualElapsedSeconds = it.actualElapsedSeconds + 1,
                        )
                    }
                } else {
                    // Faz tam doldu — son saniyeyi de elapsed'e ekle.
                    _uiState.update {
                        it.copy(
                            timeLeft = 0,
                            actualElapsedSeconds = it.actualElapsedSeconds + 1,
                        )
                    }
                    when (cur.focusSessionPhase) {
                        FocusSessionPhase.WORK -> completeWorkPhaseTransitionToBreak()
                        FocusSessionPhase.BREAK -> {
                            maybePlayBreakComplete()
                            _uiState.update { it.copy(isTimerRunning = false) }
                        }
                    }
                    break
                }
            }
        }
    }

    /**
     * WORK fazı hedefe tam ulaştığında çağrılır (timer dolduğu için elapsed =
     * hedef). Kaydedilen dakika = focusWorkMinutes (zaten elapsed = hedef).
     */
    private fun completeWorkPhaseTransitionToBreak() {
        val focus = _uiState.value.focusTask ?: return
        timerJob?.cancel()
        maybePlayWorkComplete()
        val applies = _uiState.value.focusSessionAppliesTaskReward
        val elapsedSeconds = workPhaseElapsedSecondsForSave(naturalComplete = true)
        val award = if (applies) WeightedProgressCalculator.xpAwardFor(focus.weight) else 0
        _uiState.update { s ->
            val completedAfterThis = s.pomodorosToday + 1
            val breakMin = FocusPomodoroPolicy.breakMinutesForPhase(
                FocusSessionPhase.BREAK,
                completedAfterThis,
                s.focusBreakMinutes,
                s.focusLongBreakMinutes,
            )
            s.copy(
                focusSessionPhase = FocusSessionPhase.BREAK,
                timeLeft = breakMin * 60,
                // BREAK fazı için elapsed'i sıfırla — yeni faz yeni ölçüm.
                actualElapsedSeconds = 0,
                isTimerRunning = false,
                showGlobalXpAnim = applies,
                showPomodoroCompleteCelebration = true,
            )
        }
        viewModelScope.launch {
            // SADECE GERÇEK GEÇEN SÜRE kaydedilir. Hedefe ulaşıldığı için bu
            // tam focusWorkMinutes değerine eşit ama formül her zaman aynı.
            pomodoroRepository.recordSession(
                elapsedSeconds = elapsedSeconds,
                countAsSession = true,
            )
            userProgressRepository.incrementCompletedFocusSession()
            userProgressRepository.recordStreakActivity()
            if (applies) {
                taskRepository.toggleCompleted(focus.entityId, true)
                userProgressRepository.addXp(award)
                delay(1500)
                _uiState.update { it.copy(showGlobalXpAnim = false) }
            }
        }
    }

    fun dismissPomodoroCelebration() {
        if (!_uiState.value.showPomodoroCompleteCelebration) return
        _uiState.update {
            it.copy(showPomodoroCompleteCelebration = false, isTimerRunning = true)
        }
        maybeEnableDoNotDisturbWhenTimerStarts()
        restartTimerTickerIfNeeded()
    }

    fun skipBreakAndCloseSession() {
        timerJob?.cancel()
        restoreFocusNotificationPolicy()
        _uiState.update {
            it.copy(
                focusTask = null,
                focusSessionAppliesTaskReward = true,
                isTimerRunning = false,
                timeLeft = it.focusWorkMinutes * 60,
                actualElapsedSeconds = 0,
                focusSessionPhase = FocusSessionPhase.WORK,
                showPomodoroCompleteCelebration = false,
            )
        }
    }

    fun setFocusWorkMinutes(minutes: Int) {
        val m = minutes.coerceIn(MIN_WORK_MINUTES, MAX_WORK_MINUTES)
        viewModelScope.launch {
            userProgressRepository.setFocusWorkMinutes(m)
            _uiState.update { s ->
                val inWork = s.focusTask != null && s.focusSessionPhase == FocusSessionPhase.WORK
                s.copy(
                    focusWorkMinutes = m,
                    // Aktif WORK fazında süre güncellenirse elapsed da sıfırla —
                    // hedef değişti, sayım baştan.
                    timeLeft = if (inWork) m * 60 else s.timeLeft,
                    actualElapsedSeconds = if (inWork) 0 else s.actualElapsedSeconds,
                )
            }
        }
    }

    fun setFocusBreakMinutes(minutes: Int) {
        val m = minutes.coerceIn(MIN_BREAK_MINUTES, MAX_BREAK_MINUTES)
        val longM = FocusPomodoroPolicy.longBreakMinutesFromShort(m)
            .coerceIn(MIN_LONG_BREAK_MINUTES, MAX_LONG_BREAK_MINUTES)
        viewModelScope.launch {
            userProgressRepository.setFocusBreakMinutes(m)
            userProgressRepository.setFocusLongBreakMinutes(longM)
            _uiState.update { s ->
                val inBreak = s.focusTask != null && s.focusSessionPhase == FocusSessionPhase.BREAK
                val breakMin = if (inBreak) {
                    FocusPomodoroPolicy.breakMinutesForPhase(
                        FocusSessionPhase.BREAK,
                        s.pomodorosToday.coerceAtLeast(1),
                        m,
                        longM,
                    )
                } else {
                    s.timeLeft
                }
                s.copy(
                    focusBreakMinutes = m,
                    focusLongBreakMinutes = longM,
                    timeLeft = if (inBreak) breakMin * 60 else s.timeLeft,
                    actualElapsedSeconds = if (inBreak) 0 else s.actualElapsedSeconds,
                )
            }
        }
    }

    companion object {
        const val MIN_WORK_MINUTES = 5
        const val MAX_WORK_MINUTES = 120
        const val MIN_BREAK_MINUTES = 1
        const val MAX_BREAK_MINUTES = 60
        const val MIN_LONG_BREAK_MINUTES = 5
        const val MAX_LONG_BREAK_MINUTES = 45
    }

    fun setFocusSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { userProgressRepository.setFocusSoundEnabled(enabled) }
    }

    private fun maybePlayWorkComplete() {
        if (_uiState.value.focusSoundEnabled) {
            PomodoroSoundPlayer.playWorkPhaseComplete(appContext)
        }
    }

    private fun maybePlayBreakComplete() {
        if (_uiState.value.focusSoundEnabled) {
            PomodoroSoundPlayer.playBreakPhaseComplete(appContext)
        }
    }

    // ---------- Navigation ----------

    fun setActiveTab(tab: String) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectDay(index: Int) {
        val day = timeline.getOrNull(index) ?: return
        _uiState.update {
            it.copy(selectedDayIndex = index, selectedDate = day.date)
        }
    }

    /** Yeni dinamik takvim için: doğrudan LocalDate seç (geçmiş/gelecek esnek). */
    fun selectDate(date: LocalDate) {
        val idx = timeline.indexOfFirst { it.date == date }
        _uiState.update {
            it.copy(
                selectedDate = date,
                selectedDayIndex = if (idx >= 0) idx else it.selectedDayIndex,
            )
        }
    }

    /**
     * Alt bardaki odak / Pomodoro düğmesi ve `ZenRoutes.POMODORO` çağrıları.
     * Zaten açıksa yeniden yığınlamaz (singleTop benzeri).
     */
    fun navigateToPomodoro() {
        if (_uiState.value.focusTask != null) return
        val selectedDate = _uiState.value.selectedDate
        val allTasks = _uiState.value.tasks
        val dayTasks = allTasks.filter { it.dayDate == selectedDate }
        val task = resolveFocusSessionTask(allTasks, selectedDate)
        openFocusSession(task)
        if (dayTasks.isEmpty() && isFreeFocusTask(task)) {
            postUserMessage(
                "Bu gün için görev yok — serbest odak oturumu başlatıldı.",
                isError = false,
            )
        }
    }

    fun onBottomNavSelect(route: String) {
        if (isPomodoroRoute(route)) {
            navigateToPomodoro()
        } else if (route in ZenRoutes.bottomNavTabs) {
            setActiveTab(route)
        }
    }

    // ---------- Task CRUD ----------

    fun onTaskToggle(taskId: Int, completing: Boolean) {
        val task = _uiState.value.tasks.firstOrNull { it.id == taskId } ?: return
        val snapshot = _uiState.value
        // Multiplier'ları uygula: weight * streak * (varsa) tier — Procedural Engine ekonomisi.
        val highestTier = snapshot.tieredAchievements
            .maxByOrNull { it.currentTier.rank }
            ?.currentTier
            ?: com.yusufpolat.target.gamification.BadgeTier.NONE
        val award = XpEconomyEngine.awardFor(
            weight = task.weight,
            streakDays = snapshot.streakCount,
            tier = highestTier,
        )
        _uiState.update { it.copy(showGlobalXpAnim = completing, lastXpAward = award) }
        viewModelScope.launch {
            val toggleResult = taskRepository.toggleCompleted(task.entityId, completing)
            toggleResult.onFailure { err ->
                _uiState.update { it.copy(showGlobalXpAnim = false) }
                _events.emit(ZenEvent.Toast("Görev güncellenemedi: ${err.localizedMessage ?: "bilinmeyen hata"}"))
                return@launch
            }
            if (completing) {
                userProgressRepository.addXp(award.totalXp)
                userProgressRepository.recordStreakActivity()
            } else {
                userProgressRepository.addXp(-award.totalXp)
            }
            if (completing) {
                delay(1500)
                _uiState.update { it.copy(showGlobalXpAnim = false) }
            }
        }
    }

    fun openCreateEditor(defaultCategory: String? = null) {
        _uiState.update {
            it.copy(
                taskEditor = TaskEditorState(
                    original = null,
                    text = "",
                    category = defaultCategory ?: "Genel",
                    time = null,
                    date = null,
                    weight = com.yusufpolat.target.domain.TaskWeightPalette.LOW,
                ),
            )
        }
    }

    fun openEditEditor(task: Task) {
        _uiState.update {
            it.copy(
                taskEditor = TaskEditorState(
                    original = task,
                    text = task.text,
                    category = task.category,
                    time = task.time,
                    date = task.dayDate,
                    weight = task.weight,
                ),
            )
        }
    }

    fun updateEditor(transform: TaskEditorState.() -> TaskEditorState) {
        _uiState.update { s ->
            val cur = s.taskEditor ?: return
            s.copy(taskEditor = cur.transform())
        }
    }

    fun dismissEditor() {
        _uiState.update { it.copy(taskEditor = null) }
    }

    /**
     * Geri / iptal: form temizse kapatır; kirliyse `false` döner — UI onay diyaloğu göstermeli.
     * Compose karşılığı: [androidx.activity.compose.BackHandler] (OnBackPressedCallback).
     *
     * @param editor Sheet'teki yerel metin/kategori ile birleştirilmiş anlık form;
     * verilmezse ViewModel'deki son snapshot kullanılır.
     */
    fun requestDismissEditor(editor: TaskEditorState? = null): Boolean {
        val snapshot = editor ?: _uiState.value.taskEditor ?: return true
        return if (snapshot.isDirty) {
            false
        } else {
            dismissEditor()
            true
        }
    }

    /** Onay diyaloğunda "Sil" seçildiğinde — kaydedilmemiş veriyi at ve kapat. */
    fun confirmDiscardEditor() {
        dismissEditor()
    }

    fun saveEditor() {
        val editor = _uiState.value.taskEditor ?: return
        val text = editor.text.trim()
        if (text.isEmpty()) {
            viewModelScope.launch { _events.emit(ZenEvent.Toast("Görev metni boş olamaz")) }
            return
        }
        val selectedDate = editor.date
        if (selectedDate == null) {
            viewModelScope.launch { _events.emit(ZenEvent.Toast("Tarih seçin")) }
            return
        }
        val dayIdx = com.yusufpolat.target.data.scheduleDayIndexForDateOrNegative(selectedDate)
        viewModelScope.launch {
            val original = editor.original
            val result = if (original == null) {
                val draft = Task(
                    id = 0,
                    entityId = 0L,
                    scheduleDayIndex = if (dayIdx >= 0) dayIdx else _uiState.value.selectedDayIndex,
                    dayDate = selectedDate,
                    category = editor.category.ifBlank { "Genel" },
                    text = text,
                    time = editor.time?.takeIf { it.isNotBlank() },
                    completed = false,
                    weight = editor.weight.coerceIn(0.01f, 1f),
                )
                taskRepository.add(draft, sourceTag = "manual").map { Unit }
            } else {
                val updated = original.copy(
                    scheduleDayIndex = if (dayIdx >= 0) dayIdx else original.scheduleDayIndex,
                    dayDate = selectedDate,
                    category = editor.category.ifBlank { "Genel" },
                    text = text,
                    time = editor.time?.takeIf { it.isNotBlank() },
                    weight = editor.weight.coerceIn(0.01f, 1f),
                )
                taskRepository.update(updated)
            }
            result.fold(
                onSuccess = {
                    // Eklenen görev seçili tarihten farklı bir güne aitse — kullanıcı
                    // göremez. Snackbar'da bunu açıkça belirt, sessiz başarısızlık olmasın.
                    val verb = if (original == null) "eklendi" else "güncellendi"
                    val msg = if (selectedDate != _uiState.value.selectedDate) {
                        "Görev $verb · $selectedDate tarihinde — tarihi seç görmek için"
                    } else {
                        "Görev $verb"
                    }
                    _events.emit(ZenEvent.Toast(msg))
                    _uiState.update { it.copy(taskEditor = null, selectedDate = selectedDate) }
                },
                onFailure = { err ->
                    _events.emit(
                        ZenEvent.Toast(
                            "Kaydedilemedi: ${err.localizedMessage ?: "DB hatası"}",
                        ),
                    )
                },
            )
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            taskRepository.deleteById(task.entityId).fold(
                onSuccess = {
                    _events.emit(ZenEvent.Toast("Görev silindi"))
                    _uiState.update { it.copy(taskEditor = null) }
                },
                onFailure = { err ->
                    _events.emit(
                        ZenEvent.Toast("Silinemedi: ${err.localizedMessage ?: "DB hatası"}"),
                    )
                },
            )
        }
    }

    // ---------- Plan içe aktarma (CSV / Excel) ----------

    /**
     * Dosya baytları UI katmanında (belge seçici geri çağrısında) okunmalıdır;
     * [InputStream] asenkron aktarımda kapanabildiği için burada yalnızca bayt dizisi kabul edilir.
     */
    fun notifyImportError(reason: String) {
        postUserMessage("Veri aktarılamadı: $reason", isError = true)
        _uiState.update { it.copy(importUiState = ImportUiState.Error(reason)) }
    }

    fun importSpreadsheet(fileBytes: ByteArray) {
        runPlanImport(fileBytes, importSpreadsheetUseCase::invoke)
    }

    private fun runPlanImport(
        fileBytes: ByteArray,
        useCase: suspend (ByteArray) -> Result<ImportSummary>,
    ) {
        if (fileBytes.isEmpty()) {
            notifyImportError("Dosya boş veya okunamadı")
            return
        }
        _uiState.update { it.copy(importUiState = ImportUiState.Loading) }
        postUserMessage("Veri aktarılıyor…", isError = false)
        viewModelScope.launch {
            useCase(fileBytes).fold(
                onSuccess = { summary ->
                    _uiState.update {
                        it.copy(
                            importUiState = ImportUiState.Idle,
                            selectedDate = summary.earliestTaskDate ?: it.selectedDate,
                        )
                    }
                    postUserMessage(
                        "Plan başarıyla aktarıldı. Toplam ${summary.insertedCount} adet görev eklendi.",
                        isError = false,
                    )
                    _events.emit(ZenEvent.ImportSucceeded(summary))
                },
                onFailure = { err ->
                    val msg = err.message ?: err.localizedMessage ?: "Bilinmeyen hata"
                    _uiState.update { it.copy(importUiState = ImportUiState.Error(msg)) }
                    postUserMessage("Veri aktarılamadı: $msg", isError = true)
                    _events.emit(ZenEvent.ImportFailed(msg))
                },
            )
        }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    fun clearImportError() {
        _uiState.update { s ->
            if (s.importUiState is ImportUiState.Error) {
                s.copy(importUiState = ImportUiState.Idle)
            } else {
                s
            }
        }
    }

    fun deleteImportedTasks() {
        viewModelScope.launch {
            taskRepository.deleteImportedTasks().fold(
                onSuccess = { deleted ->
                    if (deleted == 0) {
                        postUserMessage("Silinecek içe aktarılmış görev yok.", isError = false)
                    } else {
                        postUserMessage("$deleted içe aktarılmış görev silindi.", isError = false)
                        _events.emit(ZenEvent.Toast("$deleted görev silindi"))
                    }
                },
                onFailure = { err ->
                    val msg = err.message ?: "Silinemedi"
                    postUserMessage("Silinemedi: $msg", isError = true)
                },
            )
        }
    }

    private fun postUserMessage(text: String, isError: Boolean) {
        _uiState.update { it.copy(userMessage = UserMessage(text, isError)) }
    }

    // ---------- Focus session (legacy ops) ----------

    fun onFocusStart(task: Task) {
        if (_uiState.value.focusTask?.id == task.id) return
        openFocusSession(task)
    }

    private fun openFocusSession(task: Task) {
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                focusTask = task,
                focusSessionAppliesTaskReward = !task.completed && !isFreeFocusTask(task),
                timeLeft = it.focusWorkMinutes * 60,
                actualElapsedSeconds = 0,
                isTimerRunning = false,
                focusSessionPhase = FocusSessionPhase.WORK,
                showPomodoroCompleteCelebration = false,
            )
        }
    }

    fun onDismissFocusSheet() {
        // Oturumu kapamadan önce GERÇEK geçen süre varsa kaydet (kısmi pomodoro).
        // Hedef süresine ulaşmasa bile kullanıcının çabası yok sayılmaz.
        persistPendingPartialFocusIfAny()
        timerJob?.cancel()
        restoreFocusNotificationPolicy()
        _uiState.update {
            it.copy(
                focusTask = null,
                focusSessionAppliesTaskReward = true,
                isTimerRunning = false,
                timeLeft = it.focusWorkMinutes * 60,
                actualElapsedSeconds = 0,
                focusSessionPhase = FocusSessionPhase.WORK,
                showPomodoroCompleteCelebration = false,
            )
        }
    }

    fun onTimerToggle() {
        val next = !_uiState.value.isTimerRunning
        if (next) maybeEnableDoNotDisturbWhenTimerStarts()
        _uiState.update { it.copy(isTimerRunning = next) }
        if (next) restartTimerTickerIfNeeded() else timerJob?.cancel()
    }

    fun onTimerReset() {
        timerJob?.cancel()
        val s = _uiState.value
        val phase = s.focusSessionPhase
        val dur = if (phase == FocusSessionPhase.WORK) {
            s.focusWorkMinutes * 60
        } else {
            FocusPomodoroPolicy.breakMinutesForPhase(
                FocusSessionPhase.BREAK,
                s.pomodorosToday.coerceAtLeast(1),
                s.focusBreakMinutes,
                s.focusLongBreakMinutes,
            ) * 60
        }
        _uiState.update {
            it.copy(
                timeLeft = dur,
                // Reset = sayacı baştan başlat, elapsed sıfırlanır.
                actualElapsedSeconds = 0,
            )
        }
        if (_uiState.value.isTimerRunning) restartTimerTickerIfNeeded()
    }

    /**
     * Kısmi oturum: kullanıcı sheet'i kapatırken yeterli süre geçtiyse kaydet.
     */
    private fun persistPendingPartialFocusIfAny() {
        val s = _uiState.value
        if (s.focusTask == null || s.focusSessionPhase != FocusSessionPhase.WORK) return
        val elapsedSeconds = s.actualElapsedSeconds.toLong()
        if (elapsedSeconds < PomodoroRepository.MIN_RECORDABLE_SECONDS) return
        viewModelScope.launch {
            pomodoroRepository.recordSession(
                elapsedSeconds = elapsedSeconds,
                countAsSession = false,
            )
        }
    }

    fun saveJournalEntry(
        date: LocalDate = LocalDate.now(),
        mood: JournalMood,
        energy: Int,
        text: String,
    ) {
        viewModelScope.launch {
            journalRepository.upsert(
                JournalEntry(
                    date = date,
                    mood = mood,
                    energy = energy.coerceIn(1, 5),
                    text = text.trim(),
                ),
            )
        }
    }

    fun deleteJournalEntry(date: LocalDate) {
        viewModelScope.launch { journalRepository.delete(date) }
    }

    fun onTimerComplete() {
        when (_uiState.value.focusSessionPhase) {
            FocusSessionPhase.WORK -> finishFocusSessionEarlyComplete()
            FocusSessionPhase.BREAK -> skipBreakAndCloseSession()
        }
    }

    /**
     * Kullanıcı "Tamamla" / atla ile WORK fazını erken bitirdiğinde.
     * DB'ye yalnızca [actualElapsedSeconds] yazılır — yapılandırılmış süre değil.
     */
    private fun finishFocusSessionEarlyComplete() {
        val focus = _uiState.value.focusTask ?: return
        val snapshot = _uiState.value
        val elapsedSeconds = snapshot.actualElapsedSeconds.toLong()
        timerJob?.cancel()
        restoreFocusNotificationPolicy()

        if (elapsedSeconds < PomodoroRepository.MIN_RECORDABLE_SECONDS) {
            _uiState.update { s ->
                s.copy(
                    focusTask = null,
                    focusSessionAppliesTaskReward = true,
                    isTimerRunning = false,
                    timeLeft = s.focusWorkMinutes * 60,
                    actualElapsedSeconds = 0,
                    focusSessionPhase = FocusSessionPhase.WORK,
                    showPomodoroCompleteCelebration = false,
                )
            }
            viewModelScope.launch {
                _events.emit(ZenEvent.Toast("Oturum çok kısa, kaydedilmedi."))
            }
            return
        }

        val qualifiesForTaskReward = elapsedSeconds >= MIN_TASK_REWARD_SECONDS
        val applies = snapshot.focusSessionAppliesTaskReward && qualifiesForTaskReward
        val award = if (applies) WeightedProgressCalculator.xpAwardFor(focus.weight) else 0
        maybePlayWorkComplete()
        _uiState.update { s ->
            s.copy(
                focusTask = null,
                focusSessionAppliesTaskReward = true,
                isTimerRunning = false,
                timeLeft = s.focusWorkMinutes * 60,
                actualElapsedSeconds = 0,
                focusSessionPhase = FocusSessionPhase.WORK,
                showPomodoroCompleteCelebration = false,
                showGlobalXpAnim = applies,
            )
        }
        viewModelScope.launch {
            pomodoroRepository.recordSession(
                elapsedSeconds = elapsedSeconds,
                countAsSession = true,
            )
            userProgressRepository.incrementCompletedFocusSession()
            userProgressRepository.recordStreakActivity()
            if (applies) {
                taskRepository.toggleCompleted(focus.entityId, true)
                userProgressRepository.addXp(award)
                delay(1500)
                _uiState.update { it.copy(showGlobalXpAnim = false) }
            }
        }
    }

    /** Doğal tamamlanmada elapsed ≈ hedef; yine de actualElapsedSeconds esas alınır. */
    private fun workPhaseElapsedSecondsForSave(naturalComplete: Boolean): Long {
        val s = _uiState.value
        val actual = s.actualElapsedSeconds.toLong()
        if (!naturalComplete) return actual
        val configured = s.focusWorkMinutes * 60L
        return maxOf(actual, configured)
    }
}

/** Görev otomatik tamamlama + XP için minimum odak süresi (saniye). */
private const val MIN_TASK_REWARD_SECONDS = 5 * 60L
