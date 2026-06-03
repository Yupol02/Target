package com.yusufpolat.target.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.yusufpolat.target.data.ZenStreak
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * XP, streak ve odak süresi ayarlarını tutan sade DataStore deposu.
 * Görev tamamlanma durumu artık Room'daki [com.yusufpolat.target.data.db.TaskEntity.completed]
 * üzerinden yönetildiği için burada CSV listesi tutulmuyor.
 */
private val Context.userProgressDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_progress_prefs")

private val KEY_XP = intPreferencesKey("total_xp")
private val KEY_STREAK = intPreferencesKey("streak_count")
private val KEY_LAST_STREAK_DAY = stringPreferencesKey("last_streak_activity_date")
private val KEY_COMPLETED_FOCUS = intPreferencesKey("completed_focus_sessions")
private val KEY_FOCUS_WORK_MIN = intPreferencesKey("focus_work_minutes")
private val KEY_FOCUS_BREAK_MIN = intPreferencesKey("focus_break_minutes")
private val KEY_FOCUS_LONG_BREAK_MIN = intPreferencesKey("focus_long_break_minutes")
private val KEY_FOCUS_SOUND = booleanPreferencesKey("focus_sound_enabled")
private val KEY_SEED_DONE = booleanPreferencesKey("initial_seed_done_v1")

data class UserProgress(
    val totalXp: Int,
    val streakCount: Int,
    val lastStreakActivityDate: LocalDate?,
    val completedFocusSessions: Int,
    val focusWorkMinutes: Int,
    val focusBreakMinutes: Int,
    val focusLongBreakMinutes: Int,
    val focusSoundEnabled: Boolean,
)

interface UserProgressRepository {
    val progress: Flow<UserProgress>
    val isSeedDone: Flow<Boolean>

    suspend fun addXp(delta: Int)
    suspend fun setXp(value: Int)
    suspend fun recordStreakActivity(today: LocalDate = LocalDate.now())
    suspend fun incrementCompletedFocusSession()
    suspend fun setFocusWorkMinutes(value: Int)
    suspend fun setFocusBreakMinutes(value: Int)
    suspend fun setFocusLongBreakMinutes(value: Int)
    suspend fun setFocusSoundEnabled(enabled: Boolean)
    suspend fun markSeedDone()
}

@Singleton
class UserProgressRepositoryImpl @Inject constructor(
    context: Context,
) : UserProgressRepository {

    private val dataStore = context.applicationContext.userProgressDataStore

    override val progress: Flow<UserProgress> = dataStore.data.map { prefs ->
        UserProgress(
            totalXp = prefs[KEY_XP] ?: 0,
            streakCount = prefs[KEY_STREAK] ?: 0,
            lastStreakActivityDate = prefs[KEY_LAST_STREAK_DAY]?.let {
                runCatching { LocalDate.parse(it) }.getOrNull()
            },
            completedFocusSessions = prefs[KEY_COMPLETED_FOCUS] ?: 0,
            focusWorkMinutes = (prefs[KEY_FOCUS_WORK_MIN] ?: 25).coerceIn(5, 120),
            focusBreakMinutes = (prefs[KEY_FOCUS_BREAK_MIN] ?: 5).coerceIn(1, 60),
            focusLongBreakMinutes = (prefs[KEY_FOCUS_LONG_BREAK_MIN] ?: 15).coerceIn(5, 45),
            focusSoundEnabled = prefs[KEY_FOCUS_SOUND] ?: true,
        )
    }

    override val isSeedDone: Flow<Boolean> = dataStore.data.map { it[KEY_SEED_DONE] ?: false }

    override suspend fun addXp(delta: Int) {
        dataStore.edit { p ->
            val cur = p[KEY_XP] ?: 0
            p[KEY_XP] = (cur + delta).coerceAtLeast(0)
        }
    }

    override suspend fun setXp(value: Int) {
        dataStore.edit { it[KEY_XP] = value.coerceAtLeast(0) }
    }

    override suspend fun recordStreakActivity(today: LocalDate) {
        dataStore.edit { p ->
            val lastStr = p[KEY_LAST_STREAK_DAY]
            val last = lastStr?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val current = p[KEY_STREAK] ?: 0
            val (newStreak, newLast) = ZenStreak.afterActivity(today, last, current)
            p[KEY_STREAK] = newStreak
            p[KEY_LAST_STREAK_DAY] = newLast.toString()
        }
    }

    override suspend fun incrementCompletedFocusSession() {
        dataStore.edit { p ->
            val cur = p[KEY_COMPLETED_FOCUS] ?: 0
            p[KEY_COMPLETED_FOCUS] = cur + 1
        }
    }

    override suspend fun setFocusWorkMinutes(value: Int) {
        dataStore.edit { it[KEY_FOCUS_WORK_MIN] = value.coerceIn(5, 120) }
    }

    override suspend fun setFocusBreakMinutes(value: Int) {
        dataStore.edit { it[KEY_FOCUS_BREAK_MIN] = value.coerceIn(1, 60) }
    }

    override suspend fun setFocusLongBreakMinutes(value: Int) {
        dataStore.edit { it[KEY_FOCUS_LONG_BREAK_MIN] = value.coerceIn(5, 45) }
    }

    override suspend fun setFocusSoundEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_FOCUS_SOUND] = enabled }
    }

    override suspend fun markSeedDone() {
        dataStore.edit { it[KEY_SEED_DONE] = true }
    }
}
