package com.yusufpolat.target.data.migration

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.yusufpolat.target.data.JournalEntry
import com.yusufpolat.target.data.JournalMood
import com.yusufpolat.target.data.repository.JournalRepository
import com.yusufpolat.target.data.repository.PomodoroRepository
import com.yusufpolat.target.data.repository.TaskRepository
import com.yusufpolat.target.data.repository.UserProgressRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * İlk açılışta legacy `zen_habit_prefs` DataStore'undan XP, journal ve pomodoro
 * sayaçlarını Room'a taşır.
 *
 * ÖNEMLİ TASARIM KARARI:
 *  - Hiçbir örnek (seed) görev eklenmez. Kullanıcı boş bir görev tablosu ile
 *    başlar; tüm görevler yalnızca kullanıcı tarafından (manuel veya CSV/PDF
 *    import) oluşturulur. Bu, "ilk açılışta sahte 45 günlük plan" sorununu
 *    kökten çözer.
 *  - Migration `Dispatchers.IO` üzerinde çalışır; UI thread bloklanmaz.
 */
@Singleton
class InitialSeedMigrator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val taskRepository: TaskRepository,
    private val journalRepository: JournalRepository,
    private val pomodoroRepository: PomodoroRepository,
    private val userProgressRepository: UserProgressRepository,
) {

    /** İlk açılışta veya migration flag'ı yoksa çalıştırılır; idempotent ve IO-bound. */
    suspend fun runIfNeeded() = withContext(Dispatchers.IO) {
        val seedDone = userProgressRepository.isSeedDone.first()
        if (seedDone) return@withContext

        runCatching { migrateLegacyDataStore() }
        userProgressRepository.markSeedDone()
    }

    private suspend fun migrateLegacyDataStore() {
        val prefs = legacyDataStore(context).data.first()

        prefs[KEY_LEGACY_XP]?.let { xpValue ->
            userProgressRepository.setXp(xpValue)
        }

        prefs[KEY_LEGACY_JOURNAL]?.let { raw ->
            parseLegacyJournal(raw).forEach { journalRepository.upsert(it) }
        }

        prefs[KEY_LEGACY_POMODORO_DAILY]?.let { raw ->
            val map = parseLegacyPomodoroDaily(raw)
            pomodoroRepository.seedFromLegacy(map)
        }

        val completedRaw = prefs[KEY_LEGACY_COMPLETED]
        if (!completedRaw.isNullOrBlank()) {
            applyLegacyCompletions(completedRaw)
        }
    }

    private suspend fun applyLegacyCompletions(rawCsv: String) {
        val legacyIds = rawCsv.split(',').mapNotNull { it.trim().toIntOrNull() }.toSet()
        if (legacyIds.isEmpty()) return
        taskRepository.tasks.first().forEach { t ->
            if (legacyIds.contains(t.id) && !t.completed) {
                taskRepository.toggleCompleted(t.entityId, true)
            }
        }
    }

    private fun parseLegacyJournal(raw: String): List<JournalEntry> {
        return runCatching {
            val arr = JSONArray(raw)
            val out = ArrayList<JournalEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val date = LocalDate.parse(o.getString("date"))
                val moodIdx = o.optInt("mood", JournalMood.NEUTRAL.ordinal)
                    .coerceIn(0, JournalMood.entries.lastIndex)
                val mood = JournalMood.entries[moodIdx]
                val energy = o.optInt("energy", 3).coerceIn(1, 5)
                val text = o.optString("text", "")
                out += JournalEntry(date, mood, energy, text)
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun parseLegacyPomodoroDaily(raw: String): Map<LocalDate, Int> {
        return runCatching {
            val o = JSONObject(raw)
            val out = HashMap<LocalDate, Int>()
            val it = o.keys()
            while (it.hasNext()) {
                val k = it.next()
                val d = runCatching { LocalDate.parse(k) }.getOrNull() ?: continue
                out[d] = o.optInt(k, 0).coerceAtLeast(0)
            }
            out
        }.getOrDefault(emptyMap())
    }

    companion object {
        private val KEY_LEGACY_XP = intPreferencesKey("total_xp")
        private val KEY_LEGACY_COMPLETED = stringPreferencesKey("completed_task_ids_csv")
        private val KEY_LEGACY_JOURNAL = stringPreferencesKey("journal_entries_json")
        private val KEY_LEGACY_POMODORO_DAILY = stringPreferencesKey("pomodoro_daily_json")

        private val Context.legacyZenDataStore: DataStore<Preferences> by preferencesDataStore(name = "zen_habit_prefs")
        private fun legacyDataStore(context: Context): DataStore<Preferences> =
            context.applicationContext.legacyZenDataStore
    }
}
